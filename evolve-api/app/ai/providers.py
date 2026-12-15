"""Proveedores de imagen para generar los fotogramas del 360.

DemoImageProvider no llama a ninguna API: reutiliza las fotos del cliente
y les añade una etiqueta, para desarrollar y hacer la demo sin gastar
créditos. GeminiImageProvider usa la API REST de Gemini.
CloudflareImageProvider edita las fotos del cliente con FLUX.2 [klein] 4B en
Workers AI (nivel gratuito: 10.000 neuronas al día, unas 60 imágenes).
"""
import random
import uuid
import base64
import io
import json
import urllib.error
import urllib.request
from dataclasses import dataclass, field
from typing import Optional

from PIL import Image, ImageDraw

from ..constants import ANGLES

CLOUDFLARE_ENDPOINT = "https://api.cloudflare.com/client/v4/accounts/{account}/ai/run/{model}"
CLOUDFLARE_MAX_INPUTS = 4          # input_image_0 … input_image_3
CLOUDFLARE_INPUT_SIZE = 512        # las imágenes de entrada deben caber en 512x512
CLOUDFLARE_FLAGGED_RETRIES = 2     # reintentos con otra semilla si el filtro marca la salida
GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"

DIRECTOR_INSTRUCTIONS = """Eres el director de arte de un taller de modificación estética de coches.
Recibes fotos del coche del cliente (con su ángulo), fotos de las piezas que quiere montar y su petición.
Devuelve SOLO un JSON con: "piezas" (lista de piezas a montar, en inglés), "vista_maestra"
(el ángulo que mejor muestra las modificaciones, uno de: {angles}) y "prompts" (un objeto con
un prompt en inglés por cada ángulo). Cada prompt debe pedir el mismo coche, mismas piezas,
misma cámara a la altura de las ruedas, coche centrado y mismo fondo neutro de estudio."""


class ProviderError(RuntimeError):
    pass


@dataclass
class InputImage:
    data: bytes
    mime: str
    role: str                       # foto_vehiculo | referencia_pieza | version_previa
    angle: Optional[str] = None
    label: Optional[str] = None


@dataclass
class DesignInputs:
    request_text: str
    images: list[InputImage] = field(default_factory=list)

    def vehicle_photo(self, angle: str) -> Optional[InputImage]:
        return next((image for image in self.images if image.role == "foto_vehiculo" and image.angle == angle), None)

    @property
    def vehicle_photos(self) -> list[InputImage]:
        return [image for image in self.images if image.role in ("foto_vehiculo", "version_previa")]

    @property
    def references(self) -> list[InputImage]:
        return [image for image in self.images if image.role == "referencia_pieza"]


class DemoImageProvider:
    name = "demo"
    text_model = "demo"
    image_model = "demo"

    def plan(self, inputs: DesignInputs) -> dict:
        available = [image.angle for image in inputs.vehicle_photos if image.angle]
        rear = [angle for angle in ("trasera_der", "trasera_izq", "trasera") if angle in available]
        master = rear[0] if rear else (available[0] if available else "frontal_izq")
        return {"piezas": [image.label or "pieza" for image in inputs.references], "vista_maestra": master,
                "prompts": {angle: f"[demo] {inputs.request_text}" for angle in ANGLES}}

    def render_frame(self, angle: str, plan: dict, inputs: DesignInputs,
                     master: Optional[InputImage]) -> tuple[bytes, str]:
        source = inputs.vehicle_photo(angle) or master or (inputs.vehicle_photos or [None])[0]
        if source is None:
            raise ProviderError("No hay ninguna foto del vehículo para la demo")
        with Image.open(io.BytesIO(source.data)) as original:
            frame = original.convert("RGB")
        frame.thumbnail((1024, 1024))
        draw = ImageDraw.Draw(frame)
        draw.rectangle((0, 0, frame.width, 34), fill=(17, 17, 17))
        draw.text((12, 10), f"EVOLVE · DEMO · {angle}", fill=(255, 255, 255))
        output = io.BytesIO()
        frame.save(output, format="WEBP", quality=85)
        return output.getvalue(), "image/webp"


class GeminiImageProvider:
    name = "gemini"

    def __init__(self, api_key: str, text_model: str, image_model: str, timeout_seconds: int = 120):
        if not api_key:
            raise ProviderError("Falta GEMINI_API_KEY en la configuración")
        self.api_key = api_key
        self.text_model = text_model
        self.image_model = image_model
        self.timeout_seconds = timeout_seconds

    def _call(self, model: str, parts: list[dict], generation_config: Optional[dict] = None) -> dict:
        body = {"contents": [{"role": "user", "parts": parts}]}
        if generation_config:
            body["generationConfig"] = generation_config
        request = urllib.request.Request(
            GEMINI_ENDPOINT.format(model=model), data=json.dumps(body).encode(), method="POST",
            headers={"Content-Type": "application/json", "x-goog-api-key": self.api_key})
        try:
            with urllib.request.urlopen(request, timeout=self.timeout_seconds) as response:
                return json.loads(response.read())
        except urllib.error.HTTPError as error:
            detail = error.read().decode(errors="replace")[:300]
            raise ProviderError(f"Gemini respondió {error.code}: {detail}") from error
        except (urllib.error.URLError, TimeoutError) as error:
            raise ProviderError(f"No se pudo contactar con Gemini: {error}") from error

    @staticmethod
    def _image_part(image: InputImage) -> dict:
        return {"inline_data": {"mime_type": image.mime, "data": base64.b64encode(image.data).decode()}}

    def _labelled_images(self, images: list[InputImage]) -> list[dict]:
        parts = []
        for index, image in enumerate(images, start=1):
            description = (f"vehicle photo, {image.angle} view" if image.role != "referencia_pieza"
                           else f"reference part: {image.label or 'part'}")
            parts += [{"text": f"Image {index}: {description}"}, self._image_part(image)]
        return parts

    def plan(self, inputs: DesignInputs) -> dict:
        parts = [{"text": DIRECTOR_INSTRUCTIONS.format(angles=", ".join(ANGLES))},
                 *self._labelled_images(inputs.images),
                 {"text": f"Petición del cliente: {inputs.request_text}"}]
        response = self._call(self.text_model, parts, {"responseMimeType": "application/json"})
        try:
            text = response["candidates"][0]["content"]["parts"][0]["text"]
            plan = json.loads(text)
        except (KeyError, IndexError, ValueError) as error:
            raise ProviderError("La respuesta del modelo director no es un JSON válido") from error
        if plan.get("vista_maestra") not in ANGLES:
            plan["vista_maestra"] = "trasera_der"
        plan.setdefault("prompts", {})
        return plan

    def render_frame(self, angle: str, plan: dict, inputs: DesignInputs,
                     master: Optional[InputImage]) -> tuple[bytes, str]:
        base_photo = inputs.vehicle_photo(angle)
        images = ([base_photo] if base_photo else []) + inputs.references + ([master] if master else [])
        prompt = plan["prompts"].get(angle) or (
            f"Generate a realistic photo of this exact same modified car seen from the {angle.replace('_', ' ')} "
            "view. Keep the same car, parts, color and wheels. Plain light grey studio background.")
        if master:
            prompt += " The last image shows the approved design: match its parts exactly."
        response = self._call(self.image_model, [*self._labelled_images(images), {"text": prompt}],
                              {"responseModalities": ["IMAGE"]})
        for candidate in response.get("candidates", []):
            for part in candidate.get("content", {}).get("parts", []):
                inline = part.get("inline_data") or part.get("inlineData")
                if inline and inline.get("data"):
                    return base64.b64decode(inline["data"]), inline.get("mime_type") or inline.get("mimeType", "image/png")
        raise ProviderError(f"Gemini no devolvió ninguna imagen para {angle}")


def _preferred_master(inputs: DesignInputs) -> str:
    available = [image.angle for image in inputs.vehicle_photos if image.angle]
    preferred = [angle for angle in ("trasera_der", "frontal_izq", "trasera_izq", "frontal_der", "lateral_izq",
                                     "lateral_der", "trasera", "frontal") if angle in available]
    return preferred[0] if preferred else "frontal_izq"


def _nearest_photo(inputs: DesignInputs, angle: str) -> Optional[InputImage]:
    """La foto del cliente más cercana al ángulo pedido (los ángulos forman una vuelta completa)."""
    photos = [image for image in inputs.vehicle_photos if image.angle in ANGLES]
    if not photos:
        return (inputs.vehicle_photos or [None])[0]
    target = ANGLES.index(angle)

    def distance(image: InputImage) -> int:
        diff = abs(ANGLES.index(image.angle) - target)
        return min(diff, len(ANGLES) - diff)
    return min(photos, key=lambda image: (distance(image), image.role != "foto_vehiculo"))


def _shrink(image: InputImage, size: int = CLOUDFLARE_INPUT_SIZE) -> bytes:
    with Image.open(io.BytesIO(image.data)) as original:
        picture = original.convert("RGB")
    picture.thumbnail((size, size))
    output = io.BytesIO()
    picture.save(output, format="JPEG", quality=90)
    return output.getvalue()


class CloudflareImageProvider:
    """Edita cada foto del coche con FLUX.2 [klein] 4B (Workers AI, API REST con multipart)."""
    name = "cloudflare"
    text_model = "sin_director"

    def __init__(self, account_id: str, api_token: str, image_model: str, timeout_seconds: int = 120):
        if not account_id or not api_token:
            raise ProviderError("Faltan CLOUDFLARE_ACCOUNT_ID o CLOUDFLARE_API_TOKEN en la configuración")
        self.account_id = account_id
        self.api_token = api_token
        self.image_model = image_model
        self.timeout_seconds = timeout_seconds

    def plan(self, inputs: DesignInputs) -> dict:
        # Sin modelo director: así todo el gasto va a las imágenes. El prompt se monta en render_frame.
        return {"piezas": [image.label or "pieza" for image in inputs.references],
                "vista_maestra": _preferred_master(inputs), "prompts": {}}

    @staticmethod
    def _prompt(angle: str, request_text: str, has_own_photo: bool, has_master: bool, references: int) -> str:
        view = angle.replace("_izq", " left").replace("_der", " right").replace("_", " ")
        view = view.replace("trasera", "rear three-quarter" if " " in view else "rear").replace(
            "frontal", "front three-quarter" if " " in view else "front").replace("lateral", "side")
        if has_own_photo:
            prompt = (f"Edit the first image, a photo of a car seen from the {view} view. Apply exactly this "
                      f"customer request (it may be in Spanish): \"{request_text}\". Keep the same car, body, "
                      "camera angle, framing, lighting and background. Only change what the request asks for. "
                      "Photorealistic.")
        elif has_master:
            # Sin foto propia: se parte solo de la vista maestra ya editada (con dos fotos el filtro salta más).
            return (f"Same car as in the image, now seen from the {view} view, camera at wheel height, car "
                    "centered. Keep the same paint, wheels and modifications. Same background. "
                    "Blank license plate, no text, no logos, no people.")
        else:
            prompt = (f"Using the car in the first image, create a photorealistic photo of this exact same car "
                      f"seen from the {view} view, camera at wheel height, car centered, same background. "
                      f"Apply this customer request (it may be in Spanish): \"{request_text}\".")
        if has_master:
            prompt += " Image 2 shows the approved modified car: match its parts, colors and wheels exactly."
        if references:
            prompt += " The last images show the reference parts to install."
        # El filtro de Cloudflare marca muchas salidas con matrículas o texto legible.
        return prompt + " Blank license plate, no text, no logos, no people."

    def _multipart(self, fields: dict, files: list[tuple[str, bytes]]) -> tuple[bytes, str]:
        boundary = uuid.uuid4().hex
        body = io.BytesIO()
        for name, value in fields.items():
            body.write(f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n\r\n{value}\r\n'.encode())
        for name, data in files:
            body.write(f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"; filename="{name}.jpg"\r\n'
                       "Content-Type: image/jpeg\r\n\r\n".encode())
            body.write(data + b"\r\n")
        body.write(f"--{boundary}--\r\n".encode())
        return body.getvalue(), f"multipart/form-data; boundary={boundary}"

    def _call(self, fields: dict, files: list[tuple[str, bytes]]) -> dict:
        body, content_type = self._multipart(fields, files)
        request = urllib.request.Request(
            CLOUDFLARE_ENDPOINT.format(account=self.account_id, model=self.image_model), data=body, method="POST",
            headers={"Authorization": f"Bearer {self.api_token}", "Content-Type": content_type})
        try:
            with urllib.request.urlopen(request, timeout=self.timeout_seconds) as response:
                return json.loads(response.read())
        except urllib.error.HTTPError as error:
            detail = error.read().decode(errors="replace")[:300]
            if error.code == 429:
                raise ProviderError(f"Cloudflare: se ha agotado la cuota gratuita de hoy ({detail})") from error
            raise ProviderError(f"Cloudflare respondió {error.code}: {detail}") from error
        except (urllib.error.URLError, TimeoutError) as error:
            raise ProviderError(f"No se pudo contactar con Cloudflare: {error}") from error

    def render_frame(self, angle: str, plan: dict, inputs: DesignInputs,
                     master: Optional[InputImage]) -> tuple[bytes, str]:
        own_photo = inputs.vehicle_photo(angle)
        base = own_photo or _nearest_photo(inputs, angle)
        if base is None:
            raise ProviderError("No hay ninguna foto del vehículo para editar")
        if own_photo is None and master is not None:
            base, master = master, None
        images = [base] + ([master] if master else []) + inputs.references
        images = images[:CLOUDFLARE_MAX_INPUTS]
        references = max(0, len(images) - 1 - (1 if master else 0))
        fields = {"prompt": self._prompt(angle, inputs.request_text, own_photo is not None,
                                         master is not None or (own_photo is None and base.role == "version_previa"),
                                         references),
                  "width": 1024, "height": 768}
        files = [(f"input_image_{index}", _shrink(image)) for index, image in enumerate(images)]
        for attempt in range(CLOUDFLARE_FLAGGED_RETRIES):
            fields["seed"] = random.randint(1, 2**31 - 1)
            try:
                response = self._call(fields, files)
            except ProviderError as error:
                # 3030: el filtro de contenido ha marcado la imagen generada; con otra semilla suele pasar.
                if "flagged" in str(error) and attempt + 1 < CLOUDFLARE_FLAGGED_RETRIES:
                    continue
                if "flagged" in str(error) and own_photo is None and base.role == "version_previa":
                    # Ángulo sin foto del cliente: antes que tirar todo el 360, se reutiliza la vista maestra.
                    return base.data, base.mime
                raise
            if response.get("success") is False:
                errors = response.get("errors") or [{}]
                raise ProviderError(f"Cloudflare: {errors[0].get('message', 'error desconocido')}")
            break
        result = response.get("result", response)
        encoded = result.get("image") if isinstance(result, dict) else None
        if not encoded:
            raise ProviderError(f"Cloudflare no devolvió ninguna imagen para {angle}")
        try:
            with Image.open(io.BytesIO(base64.b64decode(encoded))) as generated:
                frame = generated.convert("RGB")
        except (ValueError, OSError) as error:
            raise ProviderError(f"Cloudflare devolvió una imagen no válida para {angle}") from error
        output = io.BytesIO()
        frame.save(output, format="WEBP", quality=88)
        return output.getvalue(), "image/webp"


def build_image_provider(config: dict, provider_name: str):
    if provider_name == "cloudflare":
        return CloudflareImageProvider(config["CLOUDFLARE_ACCOUNT_ID"], config["CLOUDFLARE_API_TOKEN"],
                                       config["CLOUDFLARE_IMAGE_MODEL"])
    if provider_name == "gemini":
        return GeminiImageProvider(config["GEMINI_API_KEY"], config["GEMINI_TEXT_MODEL"], config["GEMINI_IMAGE_MODEL"])
    return DemoImageProvider()

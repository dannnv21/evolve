using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Dominio;

/// <summary>
/// Mapa estado API → etiqueta y color de UI (mismo criterio que el móvil, RF-28 / RF-32).
/// No contiene reglas de transición: esas viven en la API.
/// </summary>
public static class EstadoPedidoUi
{
    private static readonly Dictionary<string, (string Etiqueta, Color Tono)> Mapa = new(StringComparer.OrdinalIgnoreCase)
    {
        ["borrador"] = ("Borrador", Colores.TextoSecundario),
        ["solicitado"] = ("Solicitud nueva", Colores.Acento),
        ["presupuestado"] = ("Presupuestado", Color.FromArgb(180, 140, 255)),
        ["aceptado"] = ("Aceptado", Color.FromArgb(120, 180, 100)),
        ["rechazado"] = ("Rechazado", Colores.Peligro),
        ["programado"] = ("Programado", Color.FromArgb(91, 156, 245)),
        ["en_proceso"] = ("En proceso", Color.FromArgb(230, 180, 60)),
        ["esperando_piezas"] = ("Esperando piezas", Color.FromArgb(230, 140, 60)),
        ["listo"] = ("Listo para recoger", Color.FromArgb(80, 200, 160)),
        ["entregado"] = ("Entregado", Color.FromArgb(120, 180, 100)),
        ["cancelado"] = ("Cancelado", Colores.TextoSecundario),
    };

    /// <summary>Transiciones permitidas según ORDER_TRANSITIONS de la API (solo las de avance de taller).</summary>
    private static readonly Dictionary<string, string[]> Transiciones = new(StringComparer.OrdinalIgnoreCase)
    {
        ["aceptado"] = ["programado", "en_proceso", "cancelado"],
        ["programado"] = ["en_proceso", "cancelado"],
        ["en_proceso"] = ["en_proceso", "esperando_piezas", "listo"],
        ["esperando_piezas"] = ["en_proceso", "listo"],
        ["listo"] = ["entregado", "en_proceso"],
        ["solicitado"] = ["cancelado"],
        ["presupuestado"] = ["cancelado"],
    };

    public static string Etiqueta(string estado) =>
        Mapa.TryGetValue(estado, out var v) ? v.Etiqueta : estado;

    public static Color Tono(string estado) =>
        Mapa.TryGetValue(estado, out var v) ? v.Tono : Colores.TextoSecundario;

    public static IReadOnlyList<string> TransicionesDesde(string estado) =>
        Transiciones.TryGetValue(estado, out var list) ? list : Array.Empty<string>();

    public static readonly string[] Pestañas =
    [
        "todas", "solicitado", "presupuestado", "aceptado", "programado",
        "en_proceso", "esperando_piezas", "listo", "entregado", "rechazado", "cancelado"
    ];

    public static string TituloPestana(string clave) => clave switch
    {
        "todas" => "Todas",
        "solicitado" => "Solicitudes nuevas",
        _ => Etiqueta(clave)
    };
}

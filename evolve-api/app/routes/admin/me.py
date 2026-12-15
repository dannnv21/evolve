from flask import Blueprint, jsonify

from ...constants import PERMISSION_MODULES
from ...db import get_db
from ...security import STAFF_ROLES, current_user, login_required

bp = Blueprint("admin_me", __name__, url_prefix="/admin")


@bp.get("/me/permissions")
@login_required
def get_my_permissions():
    """Devuelve los permisos efectivos del usuario autenticado para construir el menú del panel."""
    user = current_user()
    role = user["rol"]
    if role not in STAFF_ROLES:
        from ...errors import Forbidden
        raise Forbidden("Tu rol no tiene acceso al panel")

    if role == "admin":
        permissions = {
            module: {"puede_ver": True, "puede_editar": True}
            for module in PERMISSION_MODULES
        }
    else:
        rows = get_db().fetch_all(
            """SELECT modulo, puede_ver, puede_editar
                 FROM permisos_rol
                WHERE rol_id = (SELECT id FROM roles WHERE codigo = %s)""",
            (role,),
        )
        stored = {row["modulo"]: row for row in rows}
        permissions = {
            module: {
                "puede_ver": bool(stored.get(module, {}).get("puede_ver", False)),
                "puede_editar": bool(stored.get(module, {}).get("puede_editar", False)),
            }
            for module in PERMISSION_MODULES
        }

    return jsonify({"rol": role, "permisos": permissions})

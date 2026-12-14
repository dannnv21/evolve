using Evolve.Escritorio.Api;

namespace Evolve.Escritorio.Servicios;

public sealed record MenuItem(string Modulo, string Texto, string GlifoFluent, string GlifoAlternativo);

public static class MenuPorPermisos
{
    private static readonly MenuItem[] Items =
    [
        new("pedidos", "Pedidos", "\\uE8A7", "▣"),
        new("calendario", "Calendario", "\\uE787", "▦"),
        new("almacen", "Almacén", "\\uE7B8", "▤"),
        new("cuentas", "Cuentas", "\\uE77B", "♙"),
        new("equipo", "Equipo", "\\uE716", "♧"),
        new("informes", "Informes", "\\uE9D2", "▥"),
        new("configuracion", "Configuración", "\\uE713", "⚙")
    ];

    public static IReadOnlyList<MenuItem> Obtener(Dictionary<string, PermissionFlags> permisos) =>
        Items.Where(item => permisos.TryGetValue(item.Modulo, out var flags) && flags.PuedeVer).ToArray();
}

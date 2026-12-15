using Evolve.Escritorio.Api;
using Evolve.Escritorio.Servicios;
using Xunit;

namespace Evolve.Escritorio.Tests;

public sealed class MenuPorPermisosTests
{
    [Fact]
    public void SoloIncluyeModulosConPermisoDeLectura()
    {
        var permisos = new Dictionary<string, PermissionFlags>
        {
            ["pedidos"] = new() { PuedeVer = true, PuedeEditar = false },
            ["almacen"] = new() { PuedeVer = false, PuedeEditar = false },
            ["informes"] = new() { PuedeVer = true, PuedeEditar = true }
        };

        var menu = MenuPorPermisos.Obtener(permisos);

        Assert.Equal(new[] { "pedidos", "informes" }, menu.Select(x => x.Modulo));
    }

    [Fact]
    public void NoMuestraModulosSinEntradaDePermisos()
    {
        Assert.Empty(MenuPorPermisos.Obtener(new Dictionary<string, PermissionFlags>()));
    }
}

using Evolve.Escritorio.Dominio;
using Xunit;

namespace Evolve.Escritorio.Tests;

public sealed class EstadoPedidoUiTests
{
    [Theory]
    [InlineData("solicitado", "Solicitud nueva")]
    [InlineData("presupuestado", "Presupuestado")]
    [InlineData("en_proceso", "En proceso")]
    [InlineData("listo", "Listo para recoger")]
    [InlineData("entregado", "Entregado")]
    public void EtiquetaConocida(string estado, string esperada)
    {
        Assert.Equal(esperada, EstadoPedidoUi.Etiqueta(estado));
    }

    [Fact]
    public void TransicionesDesdeAceptadoIncluyeProgramadoYEnProceso()
    {
        var t = EstadoPedidoUi.TransicionesDesde("aceptado");
        Assert.Contains("programado", t);
        Assert.Contains("en_proceso", t);
        Assert.DoesNotContain("solicitado", t);
    }

    [Fact]
    public void TransicionesDesdeEstadoDesconocidoVacio()
    {
        Assert.Empty(EstadoPedidoUi.TransicionesDesde("no_existe"));
    }

    [Fact]
    public void PestanaSolicitadoSeLlamaSolicitudesNuevas()
    {
        Assert.Equal("Solicitudes nuevas", EstadoPedidoUi.TituloPestana("solicitado"));
    }
}

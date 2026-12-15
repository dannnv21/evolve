namespace Evolve.Escritorio.Dominio;

/// <summary>Puestos de seed (sql/evolve_bbdd.sql). Sin endpoint de listado en la API.</summary>
public static class PuestosCatalogo
{
    public static readonly (int Id, string Nombre)[] Todos =
    [
        (1, "Gerente"),
        (2, "Jefe de taller"),
        (3, "Especialista de pintura"),
        (4, "Detailer"),
        (5, "Mecánico")
    ];
}

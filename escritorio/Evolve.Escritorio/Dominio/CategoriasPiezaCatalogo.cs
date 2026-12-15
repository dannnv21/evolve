namespace Evolve.Escritorio.Dominio;

/// <summary>Categorías de pieza del seed (sql/evolve_bbdd.sql). Sin endpoint de listado.</summary>
public static class CategoriasPiezaCatalogo
{
    public static readonly (int Id, string Nombre)[] Todas =
    [
        (1, "Carrocería"),
        (2, "Vinilos"),
        (3, "Llantas"),
        (4, "Pintura"),
        (5, "Suspensión"),
        (6, "Detailing")
    ];
}

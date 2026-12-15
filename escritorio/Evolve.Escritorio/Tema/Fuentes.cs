using System.Drawing;
using System.Drawing.Text;

namespace Evolve.Escritorio.Tema;

public static class Fuentes
{
    private static readonly string Familia = ObtenerFamilia();
    public static Font Regular(float size) => new(Familia, size, FontStyle.Regular, GraphicsUnit.Point);
    public static Font Semibold(float size) => new(Familia, size, FontStyle.Bold, GraphicsUnit.Point);

    private static string ObtenerFamilia()
    {
        using var installed = new InstalledFontCollection();
        return installed.Families.Any(f => string.Equals(f.Name, "Inter", StringComparison.OrdinalIgnoreCase))
            ? "Inter" : "Segoe UI";
    }
}

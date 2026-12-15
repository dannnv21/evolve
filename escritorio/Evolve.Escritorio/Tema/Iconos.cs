using System.Drawing.Text;

namespace Evolve.Escritorio.Tema;

public static class Iconos
{
    public static bool FluentDisponible
    {
        get
        {
            using var fonts = new InstalledFontCollection();
            return fonts.Families.Any(f => string.Equals(f.Name, "Segoe Fluent Icons", StringComparison.OrdinalIgnoreCase));
        }
    }

    public static Font Fuente => new(FluentDisponible ? "Segoe Fluent Icons" : "Segoe UI Symbol", 15);
    public static string Campana => FluentDisponible ? "\\uE7F4" : "♧";
}

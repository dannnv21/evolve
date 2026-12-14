namespace Evolve.Escritorio;

internal static class Program
{
    [STAThread]
    static void Main()
    {
        ApplicationConfiguration.Initialize();
        Application.Run(new Vistas.LoginForm());
    }
}

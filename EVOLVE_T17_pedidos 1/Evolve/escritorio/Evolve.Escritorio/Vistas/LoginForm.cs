using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas;

public sealed class LoginForm : Form
{
    private readonly EvolveClient _api = new();
    private readonly TextBox _email = new() { PlaceholderText = "Correo electrónico", Width = 340 };
    private readonly TextBox _password = new() { PlaceholderText = "Contraseña", UseSystemPasswordChar = true, Width = 340 };
    private readonly Label _error = new() { ForeColor = Colores.Peligro, AutoSize = true };
    private readonly Button _login = new() { Text = "Iniciar sesión", Width = 340, Height = 44, FlatStyle = FlatStyle.Flat };

    public LoginForm()
    {
        Text = "EVOLVE · Acceso al taller";
        StartPosition = FormStartPosition.CenterScreen;
        ClientSize = new Size(520, 600);
        MinimumSize = new Size(520, 600);
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        var panel = new Panel { Width = 400, Height = 390, BackColor = Colores.Superficie, Left = 60, Top = 95, Padding = new Padding(30) };
        var title = new Label { Text = "EVOLVE", Font = Fuentes.Semibold(26), ForeColor = Colores.Texto, AutoSize = true, Top = 22, Left = 30 };
        var subtitle = new Label { Text = "Panel de gestión del taller", ForeColor = Colores.TextoSecundario, AutoSize = true, Top = 68, Left = 30 };
        _email.Left = 30; _email.Top = 130;
        _password.Left = 30; _password.Top = 185;
        _login.Left = 30; _login.Top = 255; _login.BackColor = Colores.Acento; _login.ForeColor = Color.White;
        _login.Click += async (_, _) => await EntrarAsync();
        _password.KeyDown += async (_, e) => { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; await EntrarAsync(); } };
        _error.Left = 30; _error.Top = 315;
        panel.Controls.AddRange([title, subtitle, _email, _password, _login, _error]);
        Controls.Add(panel);
        AcceptButton = _login;
    }

    private async Task EntrarAsync()
    {
        _login.Enabled = false; _error.Text = "";
        try
        {
            var login = await _api.LoginAsync(_email.Text.Trim(), _password.Text);
            if (login.Usuario.Rol == "cliente")
            {
                await _api.LogoutAsync();
                _error.Text = "El acceso de clientes se realiza desde la app móvil.";
                return;
            }
            var permissions = await _api.GetMyPermissionsAsync();
            var shell = new ShellForm(_api, login.Usuario, permissions);
            Hide(); shell.FormClosed += (_, _) => Close(); shell.Show();
        }
        catch (ApiException ex) { _error.Text = ex.Code == "INVALID_CREDENTIALS" ? "Correo o contraseña incorrectos." : ex.Message; }
        catch (HttpRequestException) { _error.Text = "No se puede conectar con la API. Comprueba que está iniciada."; }
        catch (TaskCanceledException) { _error.Text = "La API no ha respondido a tiempo."; }
        finally { _login.Enabled = true; }
    }

    protected override void Dispose(bool disposing)
    {
        if (disposing) _api.Dispose();
        base.Dispose(disposing);
    }
}

using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Cuentas;

/// <summary>Alta o edición de cuenta de usuario (RF-36).</summary>
public sealed class CuentaForm : Form
{
    private static readonly string[] Roles = ["admin", "jefe_taller", "empleado", "cliente"];

    private readonly EvolveClient _api;
    private readonly AdminUserDto? _existente;
    private readonly bool _esAlta;

    private readonly TextBox _nombre = new() { Width = 180 };
    private readonly TextBox _apellidos = new() { Width = 180 };
    private readonly TextBox _email = new() { Width = 260 };
    private readonly TextBox _usuario = new() { Width = 180 };
    private readonly TextBox _telefono = new() { Width = 140 };
    private readonly TextBox _dni = new() { Width = 140 };
    private readonly ComboBox _rol = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 180 };
    private readonly TextBox _password = new() { Width = 200 };
    private readonly CheckBox _activo = new() { Text = "Cuenta activa", AutoSize = true, Checked = true, ForeColor = Colores.Texto };
    private readonly Button _guardar = new() { Text = "Guardar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };

    public CuentaForm(EvolveClient api, AdminUserDto? existente = null)
    {
        _api = api;
        _existente = existente;
        _esAlta = existente is null;
        Text = _esAlta ? "Nueva cuenta" : $"Editar cuenta · {existente!.Nombre} {existente.Apellidos}";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(420, _esAlta ? 460 : 400);
        MaximizeBox = MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        _rol.Items.AddRange(Roles);
        if (_esAlta)
        {
            _rol.SelectedItem = "cliente";
            _password.Text = "Evolve2026!";
        }
        else
        {
            _nombre.Text = existente!.Nombre;
            _apellidos.Text = existente.Apellidos;
            _email.Text = existente.Email;
            _usuario.Text = existente.NombreUsuario ?? "";
            _telefono.Text = existente.Telefono ?? "";
            _dni.Text = existente.Dni ?? "";
            _rol.SelectedItem = Roles.Contains(existente.Rol) ? existente.Rol : "cliente";
            _activo.Checked = existente.Activo;
            _activo.Visible = false; // activar/desactivar va por status endpoint
        }

        var y = 16;
        void Row(string label, Control c, bool show = true)
        {
            if (!show) return;
            Controls.Add(new Label { Text = label, Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
            c.Left = 24; c.Top = y + 18;
            Controls.Add(c);
            y = c.Bottom + 10;
        }

        Row("Nombre", _nombre);
        Row("Apellidos", _apellidos);
        Row("Email", _email);
        Row("Nombre de usuario (opcional)", _usuario);
        Row("Teléfono", _telefono);
        Row("DNI", _dni);
        Row("Rol", _rol);
        Row("Contraseña temporal", _password, _esAlta);
        if (_esAlta)
        {
            _activo.Left = 24;
            _activo.Top = y;
            Controls.Add(_activo);
            y = _activo.Bottom + 12;
        }

        _guardar.Left = 24;
        _guardar.Top = y + 4;
        _guardar.BackColor = Colores.Acento;
        _guardar.ForeColor = Color.White;
        _guardar.FlatAppearance.BorderSize = 0;
        _guardar.Click += async (_, _) => await GuardarAsync();
        Controls.Add(_guardar);

        var cancel = new Button
        {
            Text = "Cerrar", Left = 150, Top = _guardar.Top, Width = 110, Height = 34,
            FlatStyle = FlatStyle.Flat, BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto
        };
        cancel.FlatAppearance.BorderSize = 0;
        cancel.Click += (_, _) => DialogResult = DialogResult.Cancel;
        Controls.Add(cancel);
    }

    private async Task GuardarAsync()
    {
        if (string.IsNullOrWhiteSpace(_nombre.Text) || string.IsNullOrWhiteSpace(_apellidos.Text) ||
            string.IsNullOrWhiteSpace(_email.Text))
        {
            MessageBox.Show("Nombre, apellidos y email son obligatorios.", "Cuentas");
            return;
        }
        _guardar.Enabled = false;
        try
        {
            if (_esAlta)
            {
                if (string.IsNullOrWhiteSpace(_password.Text))
                {
                    MessageBox.Show("La contraseña temporal es obligatoria.", "Cuentas");
                    return;
                }
                var body = new UserCreateRequest
                {
                    Nombre = _nombre.Text.Trim(),
                    Apellidos = _apellidos.Text.Trim(),
                    Email = _email.Text.Trim(),
                    NombreUsuario = string.IsNullOrWhiteSpace(_usuario.Text) ? null : _usuario.Text.Trim().ToLowerInvariant(),
                    Telefono = string.IsNullOrWhiteSpace(_telefono.Text) ? null : _telefono.Text.Trim(),
                    Dni = string.IsNullOrWhiteSpace(_dni.Text) ? null : _dni.Text.Trim(),
                    Rol = _rol.SelectedItem?.ToString() ?? "cliente",
                    Activo = _activo.Checked,
                    PasswordTemporal = _password.Text
                };
                await _api.CreateUserAsync(body);
            }
            else
            {
                var body = new UserUpdateRequest
                {
                    Nombre = _nombre.Text.Trim(),
                    Apellidos = _apellidos.Text.Trim(),
                    Email = _email.Text.Trim(),
                    NombreUsuario = string.IsNullOrWhiteSpace(_usuario.Text) ? null : _usuario.Text.Trim().ToLowerInvariant(),
                    Telefono = string.IsNullOrWhiteSpace(_telefono.Text) ? null : _telefono.Text.Trim(),
                    Dni = string.IsNullOrWhiteSpace(_dni.Text) ? null : _dni.Text.Trim(),
                    Rol = _rol.SelectedItem?.ToString()
                };
                await _api.UpdateUserAsync(_existente!.Id, body);
            }
            DialogResult = DialogResult.OK;
        }
        catch (ApiException ex) when (ex.Code == "LAST_ADMIN")
        {
            MessageBox.Show("No puedes dejar el sistema sin ningún administrador activo (LAST_ADMIN).", "Cuentas",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (ApiException ex) when (ex.Code is "EMAIL_EXISTS" or "DNI_EXISTS" or "USERNAME_EXISTS")
        {
            MessageBox.Show(ex.Message, "Conflicto", MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally
        {
            _guardar.Enabled = true;
        }
    }
}

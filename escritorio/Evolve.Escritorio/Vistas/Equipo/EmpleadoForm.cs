using Evolve.Escritorio.Api;
using Evolve.Escritorio.Dominio;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Equipo;

/// <summary>Alta o edición de empleado (RF-35).</summary>
public sealed class EmpleadoForm : Form
{
    private static readonly string[] RolesStaff = ["admin", "jefe_taller", "empleado"];
    private static readonly string[] Disponibilidades = ["disponible", "ausente", "vacaciones", "baja"];

    private readonly EvolveClient _api;
    private readonly EmployeeListItemDto? _existente;
    private readonly bool _esAlta;

    private readonly TextBox _nombre = new() { Width = 200 };
    private readonly TextBox _apellidos = new() { Width = 200 };
    private readonly TextBox _email = new() { Width = 280 };
    private readonly TextBox _telefono = new() { Width = 160 };
    private readonly TextBox _dni = new() { Width = 140 };
    private readonly ComboBox _rol = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 180 };
    private readonly ComboBox _puesto = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 220 };
    private readonly TextBox _especialidad = new() { Width = 220 };
    private readonly NumericUpDown _capacidad = new() { Minimum = 1, Maximum = 50, Value = 5, Width = 80 };
    private readonly DateTimePicker _fechaAlta = new() { Format = DateTimePickerFormat.Short, Width = 140 };
    private readonly TextBox _password = new() { Width = 200, UseSystemPasswordChar = false };
    private readonly ComboBox _disponibilidad = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 180 };
    private readonly DateTimePicker _ausenteHasta = new() { Format = DateTimePickerFormat.Short, Width = 140, ShowCheckBox = true, Checked = false };
    private readonly Button _guardar = new() { Text = "Guardar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };

    public EmpleadoForm(EvolveClient api, EmployeeListItemDto? existente = null)
    {
        _api = api;
        _existente = existente;
        _esAlta = existente is null;
        Text = _esAlta ? "Alta de empleado" : $"Editar empleado · {existente!.Nombre}";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(480, _esAlta ? 520 : 480);
        MaximizeBox = MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        _rol.Items.AddRange(RolesStaff);
        foreach (var p in PuestosCatalogo.Todos) _puesto.Items.Add($"{p.Id}. {p.Nombre}");
        _disponibilidad.Items.AddRange(Disponibilidades);

        if (_esAlta)
        {
            _rol.SelectedItem = "empleado";
            _puesto.SelectedIndex = 4; // Mecánico
            _fechaAlta.Value = DateTime.Today;
            _password.Text = "Evolve2026!";
            _disponibilidad.SelectedItem = "disponible";
        }
        else
        {
            // Nombre completo en listado; en edición solo campos de empleado
            var parts = existente!.Nombre.Split(' ', 2);
            _nombre.Text = parts[0];
            _apellidos.Text = parts.Length > 1 ? parts[1] : "";
            _nombre.ReadOnly = _apellidos.ReadOnly = _email.ReadOnly = true;
            _email.Text = existente.Email ?? "";
            _rol.SelectedItem = existente.Rol is not null && RolesStaff.Contains(existente.Rol)
                ? existente.Rol : "empleado";
            var puestoIdx = Array.FindIndex(PuestosCatalogo.Todos, p => p.Id == existente.PuestoId);
            _puesto.SelectedIndex = puestoIdx >= 0 ? puestoIdx : 0;
            _especialidad.Text = existente.Especialidad ?? "";
            _capacidad.Value = Math.Clamp(existente.CapacidadSemanal <= 0 ? 5 : existente.CapacidadSemanal, 1, 50);
            _disponibilidad.SelectedItem = existente.Disponibilidad ?? "disponible";
            if (existente.AusenteHasta is DateOnly d)
            {
                _ausenteHasta.Checked = true;
                _ausenteHasta.Value = d.ToDateTime(TimeOnly.MinValue);
            }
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

        Row("Nombre", _nombre, _esAlta);
        Row("Apellidos", _apellidos, _esAlta);
        Row("Email", _email, _esAlta);
        Row("Teléfono", _telefono, _esAlta);
        Row("DNI", _dni, _esAlta);
        Row("Contraseña temporal", _password, _esAlta);
        Row("Fecha de alta", _fechaAlta, _esAlta);
        Row("Rol", _rol);
        Row("Puesto", _puesto);
        Row("Especialidad", _especialidad);
        Row("Capacidad semanal (pedidos)", _capacidad);
        Row("Disponibilidad", _disponibilidad, !_esAlta);
        Row("Ausente hasta", _ausenteHasta, !_esAlta);

        _guardar.Left = 24;
        _guardar.Top = y + 8;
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
        _guardar.Enabled = false;
        try
        {
            if (_esAlta)
            {
                if (string.IsNullOrWhiteSpace(_nombre.Text) || string.IsNullOrWhiteSpace(_apellidos.Text) ||
                    string.IsNullOrWhiteSpace(_email.Text) || string.IsNullOrWhiteSpace(_password.Text))
                {
                    MessageBox.Show("Nombre, apellidos, email y contraseña temporal son obligatorios.", "Equipo");
                    return;
                }
                var body = new EmployeeCreateRequest
                {
                    Nombre = _nombre.Text.Trim(),
                    Apellidos = _apellidos.Text.Trim(),
                    Email = _email.Text.Trim(),
                    Telefono = string.IsNullOrWhiteSpace(_telefono.Text) ? null : _telefono.Text.Trim(),
                    Dni = string.IsNullOrWhiteSpace(_dni.Text) ? null : _dni.Text.Trim(),
                    Rol = _rol.SelectedItem?.ToString() ?? "empleado",
                    PuestoId = PuestosCatalogo.Todos[_puesto.SelectedIndex].Id,
                    Especialidad = string.IsNullOrWhiteSpace(_especialidad.Text) ? null : _especialidad.Text.Trim(),
                    CapacidadSemanal = (int)_capacidad.Value,
                    FechaAlta = DateOnly.FromDateTime(_fechaAlta.Value),
                    PasswordTemporal = _password.Text
                };
                await _api.CreateEmployeeAsync(body);
            }
            else
            {
                var body = new EmployeeUpdateRequest
                {
                    PuestoId = PuestosCatalogo.Todos[_puesto.SelectedIndex].Id,
                    Especialidad = string.IsNullOrWhiteSpace(_especialidad.Text) ? null : _especialidad.Text.Trim(),
                    CapacidadSemanal = (int)_capacidad.Value,
                    Rol = _rol.SelectedItem?.ToString()
                };
                await _api.UpdateEmployeeAsync(_existente!.Id, body);

                var disp = _disponibilidad.SelectedItem?.ToString() ?? "disponible";
                DateOnly? hasta = _ausenteHasta.Checked
                    ? DateOnly.FromDateTime(_ausenteHasta.Value)
                    : null;
                if (disp != (_existente.Disponibilidad ?? "disponible")
                    || hasta != _existente.AusenteHasta)
                {
                    await _api.SetEmployeeAvailabilityAsync(_existente.Id, disp, hasta);
                }
            }
            DialogResult = DialogResult.OK;
        }
        catch (ApiException ex) when (ex.Code == "LAST_ADMIN")
        {
            MessageBox.Show("No se puede dejar el taller sin ningún administrador (LAST_ADMIN).", "Equipo",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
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

using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Calendario;

/// <summary>Alta o edición de una cita del calendario (RF-33).</summary>
public sealed class EventoForm : Form
{
    private static readonly string[] Tipos = ["entrada", "trabajo", "revision", "entrega", "otro"];

    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private readonly CalendarEventDto? _existente;
    private readonly ComboBox _tipo = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 220 };
    private readonly TextBox _titulo = new() { Width = 320 };
    private readonly TextBox _descripcion = new() { Width = 320, Height = 60, Multiline = true };
    private readonly ComboBox _empleado = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 280 };
    private readonly NumericUpDown _pedidoId = new() { Minimum = 0, Maximum = 1_000_000, Width = 120 };
    private readonly DateTimePicker _inicio = new()
    {
        Format = DateTimePickerFormat.Custom, CustomFormat = "dd/MM/yyyy HH:mm",
        ShowUpDown = true, Width = 180
    };
    private readonly DateTimePicker _fin = new()
    {
        Format = DateTimePickerFormat.Custom, CustomFormat = "dd/MM/yyyy HH:mm",
        ShowUpDown = true, Width = 180
    };
    private readonly Label _slotInfo = new()
    {
        AutoSize = true, ForeColor = Colores.TextoSecundario, MaximumSize = new Size(360, 0)
    };
    private readonly Button _guardar = new() { Text = "Guardar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };
    private readonly Button _cancelar = new() { Text = "Cerrar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };
    private List<EmployeeListItemDto> _empleados = [];

    public EventoForm(EvolveClient api, bool puedeEditar, CalendarEventDto? existente = null,
        DateTime? inicioSugerido = null, int? empleadoSugerido = null)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        _existente = existente;
        Text = existente is null ? "Nueva cita" : $"Editar cita · #{existente.Id}";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(440, 420);
        MaximizeBox = false;
        MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        _tipo.Items.AddRange(Tipos);
        _tipo.SelectedItem = existente?.Tipo ?? "trabajo";
        _titulo.Text = existente?.Titulo ?? "";
        _descripcion.Text = existente?.Descripcion ?? "";
        _pedidoId.Value = existente?.PedidoId ?? 0;
        var inicio = existente?.Inicio ?? inicioSugerido ?? DateTime.Today.AddHours(9);
        var fin = existente?.Fin ?? inicio.AddHours(1);
        _inicio.Value = inicio;
        _fin.Value = fin;

        var y = 18;
        void AddRow(string label, Control control)
        {
            Controls.Add(new Label
            {
                Text = label, Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario
            });
            control.Left = 24;
            control.Top = y + 20;
            Controls.Add(control);
            y = control.Bottom + 12;
        }

        AddRow("Tipo", _tipo);
        AddRow("Título", _titulo);
        AddRow("Descripción", _descripcion);
        AddRow("Empleado", _empleado);
        AddRow("Pedido (id, opcional)", _pedidoId);
        AddRow("Inicio", _inicio);
        AddRow("Fin", _fin);

        _slotInfo.Left = 24;
        _slotInfo.Top = y;
        Controls.Add(_slotInfo);
        y = _slotInfo.Bottom + 16;

        _guardar.Left = 24;
        _guardar.Top = y;
        _guardar.BackColor = Colores.Acento;
        _guardar.ForeColor = Color.White;
        _guardar.FlatAppearance.BorderSize = 0;
        _guardar.Enabled = _puedeEditar;
        _guardar.Click += async (_, _) => await GuardarAsync();

        _cancelar.Left = 150;
        _cancelar.Top = y;
        _cancelar.BackColor = Colores.SuperficieElevada;
        _cancelar.ForeColor = Colores.Texto;
        _cancelar.FlatAppearance.BorderSize = 0;
        _cancelar.Click += (_, _) => DialogResult = DialogResult.Cancel;

        Controls.Add(_guardar);
        Controls.Add(_cancelar);

        _inicio.ValueChanged += async (_, _) => await ComprobarSlotAsync();
        _fin.ValueChanged += async (_, _) => await ComprobarSlotAsync();
        _empleado.SelectedIndexChanged += async (_, _) => await ComprobarSlotAsync();

        Load += async (_, _) =>
        {
            await CargarEmpleadosAsync(existente?.EmpleadoId ?? empleadoSugerido);
            await ComprobarSlotAsync();
        };
    }

    private async Task CargarEmpleadosAsync(int? seleccionar)
    {
        try
        {
            var result = await _api.GetEmployeesAsync();
            _empleados = result.Data;
            _empleado.Items.Clear();
            _empleado.Items.Add("(sin asignar)");
            foreach (var e in _empleados)
                _empleado.Items.Add($"{e.Nombre} · {e.Puesto ?? "—"}");
            if (seleccionar is int id)
            {
                var idx = _empleados.FindIndex(e => e.Id == id);
                _empleado.SelectedIndex = idx >= 0 ? idx + 1 : 0;
            }
            else _empleado.SelectedIndex = 0;
        }
        catch (Exception ex)
        {
            MessageBox.Show($"No se pudieron cargar empleados: {ex.Message}", "Calendario",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
            _empleado.Items.Add("(sin asignar)");
            _empleado.SelectedIndex = 0;
        }
    }

    private int? EmpleadoSeleccionadoId()
    {
        if (_empleado.SelectedIndex <= 0) return null;
        return _empleados[_empleado.SelectedIndex - 1].Id;
    }

    private async Task ComprobarSlotAsync()
    {
        var empId = EmpleadoSeleccionadoId();
        if (empId is null || _fin.Value <= _inicio.Value)
        {
            _slotInfo.Text = empId is null
                ? "Sin empleado asignado no se comprueba solape."
                : "La hora de fin debe ser posterior a la de inicio.";
            _slotInfo.ForeColor = Colores.TextoSecundario;
            return;
        }
        try
        {
            var check = await _api.CheckCalendarSlotAsync(empId.Value, _inicio.Value, _fin.Value);
            // Al editar, la propia cita no debería contar; la API /check no excluye.
            // Si hay conflicto y es la misma cita, lo tratamos como libre.
            if (_existente is not null && check.Conflictos.Count > 0)
            {
                check.Conflictos = check.Conflictos.Where(c => c.CitaId != _existente.Id).ToList();
                check.Libre = check.Conflictos.Count == 0;
            }
            if (check.Libre)
            {
                _slotInfo.Text = "Franja libre para este empleado.";
                _slotInfo.ForeColor = Colores.Acento;
            }
            else
            {
                var c = check.Conflictos.FirstOrDefault();
                _slotInfo.Text = c is null
                    ? "Franja ocupada (SLOT_TAKEN)."
                    : $"SLOT_TAKEN · conflicto con «{c.Titulo}» ({c.Inicio}–{c.Fin}).";
                _slotInfo.ForeColor = Colores.Peligro;
            }
        }
        catch (Exception ex)
        {
            _slotInfo.Text = $"No se pudo comprobar la franja: {ex.Message}";
            _slotInfo.ForeColor = Colores.TextoSecundario;
        }
    }

    private async Task GuardarAsync()
    {
        if (string.IsNullOrWhiteSpace(_titulo.Text))
        {
            MessageBox.Show("El título es obligatorio.", "Calendario");
            return;
        }
        if (_fin.Value <= _inicio.Value)
        {
            MessageBox.Show("La hora de fin debe ser posterior a la de inicio.", "Calendario");
            return;
        }

        _guardar.Enabled = false;
        try
        {
            if (_existente is null)
            {
                var body = new CalendarEventRequest
                {
                    Tipo = _tipo.SelectedItem?.ToString() ?? "trabajo",
                    Titulo = _titulo.Text.Trim(),
                    Descripcion = string.IsNullOrWhiteSpace(_descripcion.Text) ? null : _descripcion.Text.Trim(),
                    EmpleadoId = EmpleadoSeleccionadoId(),
                    PedidoId = _pedidoId.Value > 0 ? (int)_pedidoId.Value : null,
                    Inicio = _inicio.Value,
                    Fin = _fin.Value
                };
                await _api.CreateCalendarEventAsync(body);
            }
            else
            {
                var body = new CalendarEventUpdateRequest
                {
                    Tipo = _tipo.SelectedItem?.ToString(),
                    Titulo = _titulo.Text.Trim(),
                    Descripcion = string.IsNullOrWhiteSpace(_descripcion.Text) ? null : _descripcion.Text.Trim(),
                    EmpleadoId = EmpleadoSeleccionadoId(),
                    Inicio = _inicio.Value,
                    Fin = _fin.Value
                };
                await _api.UpdateCalendarEventAsync(_existente.Id, body);
            }
            DialogResult = DialogResult.OK;
        }
        catch (ApiException ex) when (ex.Code == "SLOT_TAKEN")
        {
            MessageBox.Show(
                "No se puede guardar: la franja se solapa con otra cita del mismo empleado (SLOT_TAKEN).",
                "Franja ocupada", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            await ComprobarSlotAsync();
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error al guardar", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally
        {
            _guardar.Enabled = _puedeEditar;
        }
    }
}

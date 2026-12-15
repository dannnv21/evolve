using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Configuracion;

/// <summary>Ajustes generales, negocio, avisos, permisos e IA (RF-39).</summary>
public sealed class ConfiguracionControl : UserControl
{
    private static readonly string[] Modulos =
        ["pedidos", "calendario", "almacen", "cuentas", "equipo", "informes", "configuracion"];
    private static readonly string[] Niveles = ["ninguno", "ver", "editar"];
    private static readonly string[] RolesEditables = ["jefe_taller", "empleado"];

    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private readonly TabControl _tabs = new() { Dock = DockStyle.Fill };
    private readonly Label _status = new()
    {
        Dock = DockStyle.Bottom, Height = 28, ForeColor = Colores.TextoSecundario,
        TextAlign = ContentAlignment.MiddleLeft
    };

    // General
    private readonly TextBox _gNombre = new() { Width = 320 };
    private readonly TextBox _gEmail = new() { Width = 280 };
    private readonly TextBox _gTelefono = new() { Width = 180 };
    private readonly TextBox _gHorario = new() { Width = 280 };
    private readonly TextBox _gDireccion = new() { Width = 320 };

    // Negocio
    private readonly TextBox _bRazon = new() { Width = 320 };
    private readonly TextBox _bNif = new() { Width = 160 };
    private readonly NumericUpDown _bCapacidad = new() { Minimum = 1, Maximum = 200, Value = 10, Width = 80 };
    private readonly NumericUpDown _bPlazo = new() { Minimum = 1, Maximum = 120, Value = 5, Width = 80 };
    private readonly TextBox _bDirFiscal = new() { Width = 320 };
    private readonly Label _bOcupacion = new() { AutoSize = true, ForeColor = Colores.TextoSecundario };

    // Avisos
    private readonly CheckBox _aEstado = new() { Text = "Cambios de estado de pedido", AutoSize = true, ForeColor = Colores.Texto };
    private readonly CheckBox _aPresupuesto = new() { Text = "Confirmación de presupuestos", AutoSize = true, ForeColor = Colores.Texto };
    private readonly CheckBox _aAlmacen = new() { Text = "Alertas de almacén (stock bajo)", AutoSize = true, ForeColor = Colores.Texto };
    private readonly CheckBox _aResumen = new() { Text = "Resumen diario", AutoSize = true, ForeColor = Colores.Texto };

    // IA
    private readonly NumericUpDown _iaGen = new() { Minimum = 0, Maximum = 50, Value = 3, Width = 80 };
    private readonly NumericUpDown _iaFrames = new() { Minimum = 1, Maximum = 24, Value = 8, Width = 80 };
    private readonly NumericUpDown _iaGasto = new() { DecimalPlaces = 2, Minimum = 0, Maximum = 1000, Value = 8, Width = 100 };
    private readonly CheckBox _iaDemo = new() { Text = "Modo demo (sin llamadas reales a Gemini)", AutoSize = true, ForeColor = Colores.Texto };

    // Permisos
    private readonly DataGridView _permGrid = new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        SelectionMode = DataGridViewSelectionMode.CellSelect,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, MultiSelect = false
    };
    private readonly Label _permNota = new()
    {
        Dock = DockStyle.Top, Height = 24, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(9)
    };

    public ConfiguracionControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        _tabs.TabPages.Add(BuildGeneral());
        _tabs.TabPages.Add(BuildNegocio());
        _tabs.TabPages.Add(BuildAvisos());
        _tabs.TabPages.Add(BuildIa());
        _tabs.TabPages.Add(BuildPermisos());

        Controls.Add(_tabs);
        Controls.Add(_status);

        SetEditable(_puedeEditar);
        Load += async (_, _) => await CargarTodoAsync();
    }

    private void SetEditable(bool on)
    {
        foreach (Control c in new Control[]
                 {
                     _gNombre, _gEmail, _gTelefono, _gHorario, _gDireccion,
                     _bRazon, _bNif, _bCapacidad, _bPlazo, _bDirFiscal,
                     _aEstado, _aPresupuesto, _aAlmacen, _aResumen,
                     _iaGen, _iaFrames, _iaGasto, _iaDemo, _permGrid
                 })
            c.Enabled = on;
    }

    private TabPage BuildGeneral()
    {
        var page = new TabPage("General") { BackColor = Colores.Fondo, Padding = new Padding(8) };
        var panel = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true
        };
        AddField(panel, "Nombre del taller", _gNombre);
        AddField(panel, "Email", _gEmail);
        AddField(panel, "Teléfono", _gTelefono);
        AddField(panel, "Horario", _gHorario);
        AddField(panel, "Dirección", _gDireccion);
        panel.Controls.Add(SaveButton(async () =>
        {
            var body = new GeneralSettingsDto
            {
                Nombre = _gNombre.Text.Trim(),
                Email = _gEmail.Text.Trim(),
                Telefono = _gTelefono.Text.Trim(),
                Horario = _gHorario.Text.Trim(),
                Direccion = _gDireccion.Text.Trim()
            };
            await _api.SaveGeneralSettingsAsync(body);
            _status.Text = "Ajustes generales guardados.";
        }));
        page.Controls.Add(panel);
        return page;
    }

    private TabPage BuildNegocio()
    {
        var page = new TabPage("Negocio") { BackColor = Colores.Fondo, Padding = new Padding(8) };
        var panel = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true
        };
        AddField(panel, "Razón social", _bRazon);
        AddField(panel, "NIF", _bNif);
        AddField(panel, "Capacidad máxima (pedidos)", _bCapacidad);
        AddField(panel, "Plazo medio (días)", _bPlazo);
        AddField(panel, "Dirección fiscal", _bDirFiscal);
        panel.Controls.Add(_bOcupacion);
        panel.Controls.Add(SaveButton(async () =>
        {
            var body = new BusinessSettingsDto
            {
                RazonSocial = _bRazon.Text.Trim(),
                Nif = _bNif.Text.Trim(),
                CapacidadMaxima = (int)_bCapacidad.Value,
                PlazoMedioDias = (int)_bPlazo.Value,
                DireccionFiscal = _bDirFiscal.Text.Trim()
            };
            var saved = await _api.SaveBusinessSettingsAsync(body);
            _bOcupacion.Text = $"Ocupación actual: {saved.OcupacionActual ?? 0} / {saved.CapacidadMaxima}";
            _status.Text = "Ajustes de negocio guardados.";
        }));
        page.Controls.Add(panel);
        return page;
    }

    private TabPage BuildAvisos()
    {
        var page = new TabPage("Avisos") { BackColor = Colores.Fondo, Padding = new Padding(8) };
        var panel = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true
        };
        foreach (var cb in new[] { _aEstado, _aPresupuesto, _aAlmacen, _aResumen })
        {
            cb.Margin = new Padding(0, 0, 0, 12);
            panel.Controls.Add(cb);
        }
        panel.Controls.Add(SaveButton(async () =>
        {
            var body = new AutomaticNoticesDto
            {
                CambiosEstado = _aEstado.Checked,
                ConfirmacionPresupuestos = _aPresupuesto.Checked,
                AlertasAlmacen = _aAlmacen.Checked,
                ResumenDiario = _aResumen.Checked
            };
            await _api.SaveAutomaticNoticesAsync(body);
            _status.Text = "Avisos automáticos guardados.";
        }));
        page.Controls.Add(panel);
        return page;
    }

    private TabPage BuildIa()
    {
        var page = new TabPage("IA") { BackColor = Colores.Fondo, Padding = new Padding(8) };
        var panel = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true
        };
        AddField(panel, "Generaciones diarias por cliente", _iaGen);
        AddField(panel, "Fotogramas 360º", _iaFrames);
        AddField(panel, "Gasto máximo mensual (USD)", _iaGasto);
        _iaDemo.Margin = new Padding(0, 8, 0, 12);
        panel.Controls.Add(_iaDemo);
        panel.Controls.Add(SaveButton(async () =>
        {
            var body = new AiSettingsDto
            {
                GeneracionesDiariasPorCliente = (int)_iaGen.Value,
                Fotogramas360 = (int)_iaFrames.Value,
                GastoMaximoMensualUsd = (double)_iaGasto.Value,
                ModoDemo = _iaDemo.Checked
            };
            await _api.SaveAiSettingsAsync(body);
            _status.Text = "Ajustes de IA guardados.";
        }));
        page.Controls.Add(panel);
        return page;
    }

    private TabPage BuildPermisos()
    {
        var page = new TabPage("Permisos") { BackColor = Colores.Fondo, Padding = new Padding(8) };
        _permNota.Text = "El administrador siempre tiene acceso completo.";
        _permGrid.EnableHeadersVisualStyles = false;
        _permGrid.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario, Font = Fuentes.Semibold(9)
        };
        _permGrid.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Acento,
            Font = Fuentes.Regular(9)
        };
        _permGrid.GridColor = Colores.Borde;
        _permGrid.Columns.Add(new DataGridViewTextBoxColumn
        {
            Name = "Rol", HeaderText = "Rol", ReadOnly = true, FillWeight = 100
        });
        foreach (var m in Modulos)
        {
            var col = new DataGridViewComboBoxColumn
            {
                Name = m, HeaderText = m, DataSource = Niveles.ToList(), FlatStyle = FlatStyle.Flat, FillWeight = 80
            };
            _permGrid.Columns.Add(col);
        }

        var save = SaveButton(async () =>
        {
            var roles = new List<RolePermissionsDto>();
            foreach (DataGridViewRow row in _permGrid.Rows)
            {
                if (row.IsNewRow) continue;
                var dto = new RolePermissionsDto { Rol = row.Cells["Rol"].Value?.ToString() ?? "" };
                dto.Pedidos = Cell(row, "pedidos");
                dto.Calendario = Cell(row, "calendario");
                dto.Almacen = Cell(row, "almacen");
                dto.Cuentas = Cell(row, "cuentas");
                dto.Equipo = Cell(row, "equipo");
                dto.Informes = Cell(row, "informes");
                dto.Configuracion = Cell(row, "configuracion");
                roles.Add(dto);
            }
            var result = await _api.SavePermissionsMatrixAsync(new PermissionsSaveRequest { Roles = roles });
            _status.Text = $"Permisos actualizados ({result.Actualizados ?? roles.Count} cambios).";
            await CargarPermisosAsync();
        });
        save.Dock = DockStyle.Bottom;
        page.Controls.Add(_permGrid);
        page.Controls.Add(save);
        page.Controls.Add(_permNota);
        return page;
    }

    private static string? Cell(DataGridViewRow row, string name) =>
        row.Cells[name].Value?.ToString();

    private static void AddField(FlowLayoutPanel panel, string label, Control control)
    {
        panel.Controls.Add(new Label
        {
            Text = label, AutoSize = true, ForeColor = Colores.TextoSecundario, Margin = new Padding(0, 4, 0, 0)
        });
        control.Margin = new Padding(0, 0, 0, 10);
        panel.Controls.Add(control);
    }

    private Button SaveButton(Func<Task> action)
    {
        var b = new Button
        {
            Text = "Guardar", Width = 120, Height = 34, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.Acento, ForeColor = Color.White, Enabled = _puedeEditar,
            Margin = new Padding(0, 12, 0, 0)
        };
        b.FlatAppearance.BorderSize = 0;
        b.Click += async (_, _) =>
        {
            if (!_puedeEditar) return;
            b.Enabled = false;
            try
            {
                await action();
            }
            catch (Exception ex)
            {
                MessageBox.Show(ex.Message, "Error al guardar", MessageBoxButtons.OK, MessageBoxIcon.Error);
                _status.Text = $"Error: {ex.Message}";
            }
            finally { b.Enabled = _puedeEditar; }
        };
        return b;
    }

    private async Task CargarTodoAsync()
    {
        _status.Text = "Cargando configuración…";
        var errors = new List<string>();
        try
        {
            var g = await _api.GetGeneralSettingsAsync();
            _gNombre.Text = g.Nombre ?? "";
            _gEmail.Text = g.Email ?? "";
            _gTelefono.Text = g.Telefono ?? "";
            _gHorario.Text = g.Horario ?? "";
            _gDireccion.Text = g.Direccion ?? "";
        }
        catch (Exception ex) { errors.Add($"General: {ex.Message}"); }

        try
        {
            var b = await _api.GetBusinessSettingsAsync();
            _bRazon.Text = b.RazonSocial ?? "";
            _bNif.Text = b.Nif ?? "";
            if (b.CapacidadMaxima is int cap) _bCapacidad.Value = Math.Clamp(cap, 1, 200);
            if (b.PlazoMedioDias is int pl) _bPlazo.Value = Math.Clamp(pl, 1, 120);
            _bDirFiscal.Text = b.DireccionFiscal ?? "";
            _bOcupacion.Text = $"Ocupación actual: {b.OcupacionActual ?? 0} / {b.CapacidadMaxima ?? (int)_bCapacidad.Value}";
        }
        catch (Exception ex) { errors.Add($"Negocio: {ex.Message}"); }

        try
        {
            var a = await _api.GetAutomaticNoticesAsync();
            _aEstado.Checked = a.CambiosEstado;
            _aPresupuesto.Checked = a.ConfirmacionPresupuestos;
            _aAlmacen.Checked = a.AlertasAlmacen;
            _aResumen.Checked = a.ResumenDiario;
        }
        catch (Exception ex) { errors.Add($"Avisos: {ex.Message}"); }

        try
        {
            var ia = await _api.GetAiSettingsAsync();
            _iaGen.Value = Math.Clamp(ia.GeneracionesDiariasPorCliente, 0, 50);
            _iaFrames.Value = Math.Clamp(ia.Fotogramas360, 1, 24);
            _iaGasto.Value = (decimal)Math.Clamp(ia.GastoMaximoMensualUsd, 0, 1000);
            _iaDemo.Checked = ia.ModoDemo;
        }
        catch (Exception ex) { errors.Add($"IA: {ex.Message}"); }

        try { await CargarPermisosAsync(); }
        catch (Exception ex) { errors.Add($"Permisos: {ex.Message}"); }

        _status.Text = errors.Count == 0
            ? "Configuración cargada."
            : "Algunos apartados no se cargaron: " + string.Join(" · ", errors);
    }

    private async Task CargarPermisosAsync()
    {
        var matrix = await _api.GetPermissionsMatrixAsync();
        _permNota.Text = matrix.Nota ?? "El administrador siempre tiene acceso completo.";
        _permGrid.Rows.Clear();
        foreach (var role in RolesEditables)
        {
            var r = matrix.Roles.FirstOrDefault(x => x.Rol == role) ?? new RolePermissionsDto { Rol = role };
            var idx = _permGrid.Rows.Add(role);
            SetLevel(idx, "pedidos", r.Pedidos);
            SetLevel(idx, "calendario", r.Calendario);
            SetLevel(idx, "almacen", r.Almacen);
            SetLevel(idx, "cuentas", r.Cuentas);
            SetLevel(idx, "equipo", r.Equipo);
            SetLevel(idx, "informes", r.Informes);
            SetLevel(idx, "configuracion", r.Configuracion);
        }
    }

    private void SetLevel(int row, string module, string? level)
    {
        var value = level is not null && Niveles.Contains(level) ? level : "ninguno";
        _permGrid.Rows[row].Cells[module].Value = value;
    }
}

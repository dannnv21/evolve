using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Equipo;

/// <summary>Gestión de equipo: alta, disponibilidad y baja (RF-35).</summary>
public sealed class EquipoControl : UserControl
{
    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private readonly ComboBox _filtroDisp = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 160, Height = 32 };
    private readonly Button _nuevo = new() { Text = "Alta empleado", Width = 130, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _refrescar = new() { Text = "Actualizar", Width = 100, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly DataGridView _grid = new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        ReadOnly = true, SelectionMode = DataGridViewSelectionMode.FullRowSelect,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, MultiSelect = false
    };
    private readonly Label _status = new()
    {
        Dock = DockStyle.Bottom, Height = 28, ForeColor = Colores.TextoSecundario,
        TextAlign = ContentAlignment.MiddleLeft
    };

    public EquipoControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        _filtroDisp.Items.AddRange(["Todas", "disponible", "ausente", "vacaciones", "baja"]);
        _filtroDisp.SelectedIndex = 0;
        Estilo(_refrescar);
        _nuevo.FlatAppearance.BorderSize = 0;
        _nuevo.BackColor = Colores.Acento;
        _nuevo.ForeColor = Color.White;
        _nuevo.Enabled = _puedeEditar;

        var bar = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 4, 0, 4)
        };
        foreach (var c in new Control[] { _filtroDisp, _nuevo, _refrescar })
        {
            c.Margin = new Padding(0, 0, 8, 0);
            bar.Controls.Add(c);
        }

        _grid.EnableHeadersVisualStyles = false;
        _grid.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario, Font = Fuentes.Semibold(9)
        };
        _grid.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Acento,
            Font = Fuentes.Regular(9)
        };
        _grid.GridColor = Colores.Borde;
        _grid.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Nombre", HeaderText = "Nombre", FillWeight = 130 },
            new DataGridViewTextBoxColumn { Name = "Rol", HeaderText = "Rol", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Puesto", HeaderText = "Puesto", FillWeight = 120 },
            new DataGridViewTextBoxColumn { Name = "Especialidad", HeaderText = "Especialidad", FillWeight = 100 },
            new DataGridViewTextBoxColumn { Name = "Disp", HeaderText = "Disponibilidad", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Capacidad", HeaderText = "Cap./carga", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Pedidos", HeaderText = "Pedidos activos", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Email", HeaderText = "Email", FillWeight = 140 }
        );

        Controls.Add(_grid);
        Controls.Add(_status);
        Controls.Add(bar);

        _refrescar.Click += async (_, _) => await CargarAsync();
        _filtroDisp.SelectedIndexChanged += async (_, _) => await CargarAsync();
        _nuevo.Click += async (_, _) => await AbrirFormAsync(null);
        _grid.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex >= 0 && _grid.Rows[e.RowIndex].Tag is EmployeeListItemDto emp)
                await AbrirFormAsync(emp);
        };

        var ctx = new ContextMenuStrip();
        ctx.Items.Add("Editar", null, async (_, _) =>
        {
            if (_grid.CurrentRow?.Tag is EmployeeListItemDto emp) await AbrirFormAsync(emp);
        });
        if (_puedeEditar)
        {
            ctx.Items.Add("Dar de baja", null, async (_, _) =>
            {
                if (_grid.CurrentRow?.Tag is EmployeeListItemDto emp) await BajaAsync(emp);
            });
        }
        _grid.ContextMenuStrip = ctx;

        Load += async (_, _) => await CargarAsync();
    }

    private static void Estilo(Button b)
    {
        b.FlatStyle = FlatStyle.Flat;
        b.FlatAppearance.BorderSize = 0;
        b.BackColor = Colores.SuperficieElevada;
        b.ForeColor = Colores.Texto;
    }

    private async Task CargarAsync()
    {
        _status.Text = "Cargando equipo…";
        _grid.Rows.Clear();
        try
        {
            string? disp = _filtroDisp.SelectedIndex <= 0 ? null : _filtroDisp.SelectedItem?.ToString();
            var result = await _api.GetEmployeesAsync(disp);
            foreach (var e in result.Data)
            {
                var idx = _grid.Rows.Add(
                    e.Nombre,
                    e.Rol?.Replace('_', ' ') ?? "—",
                    e.Puesto ?? "—",
                    e.Especialidad ?? "—",
                    e.Disponibilidad ?? "—",
                    $"{e.CapacidadSemanal} · {e.CargaPct}%",
                    e.PedidosActivos,
                    e.Email ?? "—"
                );
                _grid.Rows[idx].Tag = e;
                if (e.Disponibilidad is "ausente" or "vacaciones" or "baja")
                    _grid.Rows[idx].DefaultCellStyle.ForeColor = Colores.TextoSecundario;
            }
            _status.Text = $"{result.Total} empleado(s)";
        }
        catch (Exception ex)
        {
            _status.Text = $"Error: {ex.Message}";
        }
    }

    private async Task AbrirFormAsync(EmployeeListItemDto? emp)
    {
        if (!_puedeEditar && emp is null) return;
        using var form = new EmpleadoForm(_api, emp);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
            await CargarAsync();
    }

    private async Task BajaAsync(EmployeeListItemDto emp)
    {
        if (emp.PedidosActivos > 0)
        {
            MessageBox.Show(
                $"No se puede dar de baja: tiene {emp.PedidosActivos} pedido(s) activo(s). Reasígnalos antes (EMPLOYEE_HAS_ORDERS).",
                "Baja de empleado", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            return;
        }
        var ok = MessageBox.Show(
            $"¿Dar de baja a {emp.Nombre}? Se marcará fecha de baja y se desactivará su cuenta (sin borrar historial).",
            "Confirmar baja", MessageBoxButtons.YesNo, MessageBoxIcon.Question);
        if (ok != DialogResult.Yes) return;
        try
        {
            await _api.RemoveEmployeeAsync(emp.Id);
            await CargarAsync();
        }
        catch (ApiException ex) when (ex.Code == "EMPLOYEE_HAS_ORDERS")
        {
            MessageBox.Show(ex.Message, "Baja bloqueada", MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}

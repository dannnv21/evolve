using Evolve.Escritorio.Api;
using Evolve.Escritorio.Dominio;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Pedidos;

/// <summary>Listado de pedidos con pestañas por estado (RF-28, RF-34).</summary>
public sealed class PedidosControl : UserControl
{
    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private string _estadoFiltro = "solicitado";
    private readonly FlowLayoutPanel _tabs = new()
    {
        Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight,
        WrapContents = false, AutoScroll = true, Padding = new Padding(0, 0, 0, 8)
    };
    private readonly TextBox _buscar = new()
    {
        PlaceholderText = "Buscar cliente, matrícula…", Width = 260, Height = 32
    };
    private readonly Button _refrescar = new() { Text = "Actualizar", Width = 110, Height = 32, FlatStyle = FlatStyle.Flat };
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
    private readonly List<Button> _tabButtons = [];

    public PedidosControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        foreach (var clave in EstadoPedidoUi.Pestañas)
        {
            var key = clave;
            var btn = new Button
            {
                Text = EstadoPedidoUi.TituloPestana(key),
                Height = 32, AutoSize = true, FlatStyle = FlatStyle.Flat,
                BackColor = key == _estadoFiltro ? Colores.SuperficieElevada : Colores.Superficie,
                ForeColor = key == _estadoFiltro ? Colores.Acento : Colores.Texto,
                Font = Fuentes.Regular(9), Margin = new Padding(0, 0, 6, 0),
                Padding = new Padding(10, 0, 10, 0)
            };
            btn.FlatAppearance.BorderSize = 0;
            btn.Click += (_, _) =>
            {
                _estadoFiltro = key;
                ResaltarPestanas();
                _ = CargarAsync();
            };
            _tabs.Controls.Add(btn);
            _tabButtons.Add(btn);
        }

        var toolbar = new Panel { Dock = DockStyle.Top, Height = 48, Padding = new Padding(0, 4, 0, 8) };
        _buscar.Left = 0; _buscar.Top = 4;
        _refrescar.Left = 270; _refrescar.Top = 4;
        _refrescar.BackColor = Colores.SuperficieElevada; _refrescar.ForeColor = Colores.Texto;
        _refrescar.FlatAppearance.BorderSize = 0;
        _refrescar.Click += async (_, _) => await CargarAsync();
        _buscar.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; await CargarAsync(); }
        };
        toolbar.Controls.AddRange([_buscar, _refrescar]);

        EstiloGrid();
        _grid.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex < 0) return;
            if (_grid.Rows[e.RowIndex].Tag is int id) await AbrirDetalleAsync(id);
        };

        Controls.Add(_grid);
        Controls.Add(_status);
        Controls.Add(toolbar);
        Controls.Add(_tabs);

        Load += async (_, _) => await CargarAsync();
    }

    private void EstiloGrid()
    {
        _grid.EnableHeadersVisualStyles = false;
        _grid.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario,
            Font = Fuentes.Semibold(9), SelectionBackColor = Colores.SuperficieElevada
        };
        _grid.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Acento,
            Font = Fuentes.Regular(9), Padding = new Padding(4)
        };
        _grid.GridColor = Colores.Borde;
        _grid.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Codigo", HeaderText = "Código", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Cliente", HeaderText = "Cliente", FillWeight = 120 },
            new DataGridViewTextBoxColumn { Name = "Vehiculo", HeaderText = "Vehículo", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Servicio", HeaderText = "Servicio", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Estado", HeaderText = "Estado", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Responsable", HeaderText = "Responsable", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Presupuesto", HeaderText = "Presupuesto", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Fecha", HeaderText = "Fecha pref.", FillWeight = 80 }
        );
    }

    private void ResaltarPestanas()
    {
        for (var i = 0; i < _tabButtons.Count; i++)
        {
            var key = EstadoPedidoUi.Pestañas[i];
            var activo = key == _estadoFiltro;
            _tabButtons[i].BackColor = activo ? Colores.SuperficieElevada : Colores.Superficie;
            _tabButtons[i].ForeColor = activo ? Colores.Acento : Colores.Texto;
        }
    }

    private async Task CargarAsync()
    {
        _status.Text = "Cargando pedidos…";
        _grid.Rows.Clear();
        try
        {
            var result = await _api.GetOrdersAsync(_estadoFiltro, _buscar.Text.Trim(), limit: 100);
            foreach (var o in result.Data)
            {
                var veh = o.Vehiculo is null ? "—"
                    : $"{o.Vehiculo.Marca} {o.Vehiculo.Modelo} · {o.Vehiculo.Matricula}";
                var idx = _grid.Rows.Add(
                    o.Codigo,
                    o.Cliente?.Nombre ?? "—",
                    veh,
                    o.Servicio ?? "—",
                    EstadoPedidoUi.Etiqueta(o.Estado),
                    o.Responsable?.Nombre ?? "—",
                    o.Presupuesto?.Total is { } t ? $"{t} €" : "—",
                    o.FechaPreferida?.ToString("dd/MM/yyyy") ?? "—"
                );
                _grid.Rows[idx].Tag = o.Id;
                _grid.Rows[idx].Cells["Estado"].Style.ForeColor = EstadoPedidoUi.Tono(o.Estado);
            }
            _status.Text = $"{result.Total} pedido(s) · doble clic para abrir";
        }
        catch (ApiException ex) { _status.Text = $"Error: {ex.Message}"; }
        catch (HttpRequestException) { _status.Text = "No se pudo conectar con la API."; }
        catch (TaskCanceledException) { _status.Text = "La API no respondió a tiempo."; }
    }

    private async Task AbrirDetalleAsync(int orderId)
    {
        using var form = new DetallePedidoForm(_api, orderId, _puedeEditar);
        form.ShowDialog(FindForm());
        await CargarAsync();
    }
}

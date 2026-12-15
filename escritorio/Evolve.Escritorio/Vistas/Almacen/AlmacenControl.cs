using Evolve.Escritorio.Api;
using Evolve.Escritorio.Dominio;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Almacen;

/// <summary>Almacén y compras (RF-37, LC-09): stock por movimientos, avisos y recepción única.</summary>
public sealed class AlmacenControl : UserControl
{
    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private List<SupplierDto> _proveedores = [];
    private List<PartDto> _piezasCache = [];

    private readonly Label _kpi = new()
    {
        Dock = DockStyle.Top, Height = 28, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(9)
    };
    private readonly TabControl _tabs = new() { Dock = DockStyle.Fill };

    // Piezas
    private readonly ComboBox _filtroStock = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 120, Height = 32 };
    private readonly ComboBox _filtroCat = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 140, Height = 32 };
    private readonly TextBox _buscar = new() { PlaceholderText = "Ref. o nombre…", Width = 180, Height = 32 };
    private readonly DataGridView _gridPiezas = NewGrid();
    private readonly Label _statusPiezas = new()
    {
        Dock = DockStyle.Bottom, Height = 26, ForeColor = Colores.TextoSecundario, TextAlign = ContentAlignment.MiddleLeft
    };

    // Compras
    private readonly ComboBox _filtroEstado = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 140, Height = 32 };
    private readonly DataGridView _gridCompras = NewGrid();
    private readonly Label _statusCompras = new()
    {
        Dock = DockStyle.Bottom, Height = 26, ForeColor = Colores.TextoSecundario, TextAlign = ContentAlignment.MiddleLeft
    };

    public AlmacenControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        ConfigurarGridPiezas();
        ConfigurarGridCompras();

        var tabPiezas = new TabPage("Piezas") { BackColor = Colores.Fondo };
        var barP = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 4, 0, 4)
        };
        _filtroStock.Items.AddRange(["Todos", "critico", "bajo", "correcto"]);
        _filtroStock.SelectedIndex = 0;
        _filtroCat.Items.Add("Todas las categorías");
        foreach (var c in CategoriasPiezaCatalogo.Todas) _filtroCat.Items.Add($"{c.Id}. {c.Nombre}");
        _filtroCat.SelectedIndex = 0;
        var btnNueva = Btn("Nueva pieza", accent: true);
        var btnAjuste = Btn("Ajustar stock");
        var btnMovs = Btn("Movimientos");
        var btnRefP = Btn("Actualizar");
        btnNueva.Enabled = btnAjuste.Enabled = _puedeEditar;
        foreach (var c in new Control[] { _filtroStock, _filtroCat, _buscar, btnNueva, btnAjuste, btnMovs, btnRefP })
        {
            c.Margin = new Padding(0, 0, 8, 0);
            barP.Controls.Add(c);
        }
        tabPiezas.Controls.Add(_gridPiezas);
        tabPiezas.Controls.Add(_statusPiezas);
        tabPiezas.Controls.Add(barP);

        var tabCompras = new TabPage("Compras") { BackColor = Colores.Fondo };
        var barC = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 4, 0, 4)
        };
        _filtroEstado.Items.AddRange(["Todas", "pedido", "en_transito", "recibido", "cancelado"]);
        _filtroEstado.SelectedIndex = 0;
        var btnCompra = Btn("Nueva compra", accent: true);
        var btnRecibir = Btn("Recibir");
        var btnCancelar = Btn("Cancelar compra");
        var btnRefC = Btn("Actualizar");
        btnCompra.Enabled = btnRecibir.Enabled = btnCancelar.Enabled = _puedeEditar;
        foreach (var c in new Control[] { _filtroEstado, btnCompra, btnRecibir, btnCancelar, btnRefC })
        {
            c.Margin = new Padding(0, 0, 8, 0);
            barC.Controls.Add(c);
        }
        tabCompras.Controls.Add(_gridCompras);
        tabCompras.Controls.Add(_statusCompras);
        tabCompras.Controls.Add(barC);

        _tabs.TabPages.Add(tabPiezas);
        _tabs.TabPages.Add(tabCompras);
        Controls.Add(_tabs);
        Controls.Add(_kpi);

        btnRefP.Click += async (_, _) => await CargarPiezasAsync();
        btnRefC.Click += async (_, _) => await CargarComprasAsync();
        _filtroStock.SelectedIndexChanged += async (_, _) => await CargarPiezasAsync();
        _filtroCat.SelectedIndexChanged += async (_, _) => await CargarPiezasAsync();
        _filtroEstado.SelectedIndexChanged += async (_, _) => await CargarComprasAsync();
        _buscar.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; await CargarPiezasAsync(); }
        };
        btnNueva.Click += async (_, _) => await NuevaPiezaAsync();
        btnAjuste.Click += async (_, _) => await AjusteAsync();
        btnMovs.Click += async (_, _) => await VerMovimientosAsync();
        btnCompra.Click += async (_, _) => await NuevaCompraAsync();
        btnRecibir.Click += async (_, _) => await RecibirAsync();
        btnCancelar.Click += async (_, _) => await CancelarCompraAsync();
        _gridPiezas.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex >= 0 && _gridPiezas.Rows[e.RowIndex].Tag is PartDto p && _puedeEditar)
                await EditarPiezaAsync(p);
        };

        Load += async (_, _) =>
        {
            await CargarProveedoresAsync();
            await CargarResumenAsync();
            await CargarPiezasAsync();
            await CargarComprasAsync();
        };
    }

    private static DataGridView NewGrid() => new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        ReadOnly = true, SelectionMode = DataGridViewSelectionMode.FullRowSelect,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, MultiSelect = false
    };

    private static Button Btn(string text, bool accent = false)
    {
        var b = new Button
        {
            Text = text, Width = accent ? 120 : 110, Height = 32, FlatStyle = FlatStyle.Flat,
            BackColor = accent ? Colores.Acento : Colores.SuperficieElevada,
            ForeColor = accent ? Color.White : Colores.Texto
        };
        b.FlatAppearance.BorderSize = 0;
        return b;
    }

    private void ConfigurarGridPiezas()
    {
        StyleGrid(_gridPiezas);
        _gridPiezas.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Ref", HeaderText = "Ref.", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Nombre", HeaderText = "Nombre", FillWeight = 150 },
            new DataGridViewTextBoxColumn { Name = "Cat", HeaderText = "Categoría", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Stock", HeaderText = "Stock", FillWeight = 55 },
            new DataGridViewTextBoxColumn { Name = "Min", HeaderText = "Mín.", FillWeight = 50 },
            new DataGridViewTextBoxColumn { Name = "Estado", HeaderText = "Estado", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Ubic", HeaderText = "Ubicación", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Prov", HeaderText = "Proveedor", FillWeight = 100 },
            new DataGridViewTextBoxColumn { Name = "PVP", HeaderText = "PVP", FillWeight = 60 }
        );
    }

    private void ConfigurarGridCompras()
    {
        StyleGrid(_gridCompras);
        _gridCompras.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Codigo", HeaderText = "Código", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Prov", HeaderText = "Proveedor", FillWeight = 120 },
            new DataGridViewTextBoxColumn { Name = "Estado", HeaderText = "Estado", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Fecha", HeaderText = "Pedido", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Entrega", HeaderText = "Entrega prev.", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Lineas", HeaderText = "Líneas", FillWeight = 200 }
        );
    }

    private static void StyleGrid(DataGridView g)
    {
        g.EnableHeadersVisualStyles = false;
        g.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario, Font = Fuentes.Semibold(9)
        };
        g.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Acento,
            Font = Fuentes.Regular(9)
        };
        g.GridColor = Colores.Borde;
    }

    private async Task CargarProveedoresAsync()
    {
        try
        {
            var result = await _api.GetSuppliersAsync();
            _proveedores = result.Data;
        }
        catch { _proveedores = []; }
    }

    private async Task CargarResumenAsync()
    {
        try
        {
            var s = await _api.GetWarehouseSummaryAsync();
            _kpi.Text = $"Referencias: {s.Referencias}  ·  Stock bajo: {s.StockBajo}  ·  Crítico: {s.StockCritico}  ·  Compras en camino: {s.PedidosEnCamino}";
            if (s.StockCritico > 0)
                _kpi.ForeColor = Colores.Peligro;
            else if (s.StockBajo > 0)
                _kpi.ForeColor = Color.FromArgb(230, 180, 80);
            else
                _kpi.ForeColor = Colores.TextoSecundario;
        }
        catch (Exception ex)
        {
            _kpi.Text = $"No se pudo cargar el resumen: {ex.Message}";
        }
    }

    private async Task CargarPiezasAsync()
    {
        _statusPiezas.Text = "Cargando piezas…";
        _gridPiezas.Rows.Clear();
        try
        {
            string? stock = _filtroStock.SelectedIndex <= 0 ? null : _filtroStock.SelectedItem?.ToString();
            int? cat = _filtroCat.SelectedIndex <= 0 ? null : CategoriasPiezaCatalogo.Todas[_filtroCat.SelectedIndex - 1].Id;
            var q = string.IsNullOrWhiteSpace(_buscar.Text) ? null : _buscar.Text.Trim();
            var result = await _api.GetPartsAsync(stock, cat, q, limit: 100);
            _piezasCache = result.Data;
            foreach (var p in result.Data)
            {
                var idx = _gridPiezas.Rows.Add(
                    p.Referencia, p.Nombre, p.Categoria ?? "—",
                    p.Stock, p.StockMinimo, p.EstadoStock ?? "—",
                    p.Ubicacion ?? "—", p.Proveedor ?? "—",
                    p.PrecioVenta is null ? "—" : $"{p.PrecioVenta} €"
                );
                _gridPiezas.Rows[idx].Tag = p;
                if (p.EstadoStock == "critico")
                    _gridPiezas.Rows[idx].DefaultCellStyle.ForeColor = Colores.Peligro;
                else if (p.EstadoStock == "bajo")
                    _gridPiezas.Rows[idx].DefaultCellStyle.ForeColor = Color.FromArgb(230, 180, 80);
            }
            _statusPiezas.Text = $"{result.Total} pieza(s)";
        }
        catch (Exception ex)
        {
            _statusPiezas.Text = $"Error: {ex.Message}";
        }
    }

    private async Task CargarComprasAsync()
    {
        _statusCompras.Text = "Cargando compras…";
        _gridCompras.Rows.Clear();
        try
        {
            string? estado = _filtroEstado.SelectedIndex <= 0 ? null : _filtroEstado.SelectedItem?.ToString();
            var result = await _api.GetPurchaseOrdersAsync(estado);
            foreach (var c in result.Data)
            {
                var lineas = string.Join(" · ", c.Lineas.Select(l =>
                    $"{l.Pieza ?? l.Nombre} {l.CantidadRecibida}/{l.Cantidad}"));
                var idx = _gridCompras.Rows.Add(
                    c.Codigo ?? $"#{c.Id}",
                    c.Proveedor ?? "—",
                    c.Estado.Replace('_', ' '),
                    c.FechaPedido?.ToString("dd/MM/yyyy") ?? "—",
                    c.EntregaPrevista?.ToString("dd/MM/yyyy") ?? "—",
                    lineas
                );
                _gridCompras.Rows[idx].Tag = c;
            }
            _statusCompras.Text = $"{result.Total} compra(s)";
        }
        catch (Exception ex)
        {
            _statusCompras.Text = $"Error: {ex.Message}";
        }
    }

    private async Task NuevaPiezaAsync()
    {
        using var form = new PiezaForm(_api, _proveedores);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
        {
            await CargarPiezasAsync();
            await CargarResumenAsync();
        }
    }

    private async Task EditarPiezaAsync(PartDto p)
    {
        using var form = new PiezaForm(_api, _proveedores, p);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
            await CargarPiezasAsync();
    }

    private async Task AjusteAsync()
    {
        if (_gridPiezas.CurrentRow?.Tag is not PartDto p)
        {
            MessageBox.Show("Selecciona una pieza.", "Ajuste");
            return;
        }
        using var form = new AjusteStockForm(_api, p);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
        {
            await CargarPiezasAsync();
            await CargarResumenAsync();
        }
    }

    private async Task VerMovimientosAsync()
    {
        if (_gridPiezas.CurrentRow?.Tag is not PartDto p)
        {
            MessageBox.Show("Selecciona una pieza.", "Movimientos");
            return;
        }
        try
        {
            var movs = await _api.GetPartMovementsAsync(p.Id, limit: 30);
            if (movs.Data.Count == 0)
            {
                MessageBox.Show("Sin movimientos para esta pieza.", p.Referencia);
                return;
            }
            var texto = string.Join("\n", movs.Data.Select(m =>
                $"{m.CreadoEn:dd/MM HH:mm}  {m.Tipo}  {(m.Cantidad >= 0 ? "+" : "")}{m.Cantidad}  → stock {m.StockResultante}  {m.Motivo ?? ""}  ({m.Usuario ?? "—"})"));
            MessageBox.Show(texto, $"Movimientos · {p.Referencia}", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task NuevaCompraAsync()
    {
        if (_piezasCache.Count == 0)
            await CargarPiezasAsync();
        if (_proveedores.Count == 0 || _piezasCache.Count == 0)
        {
            MessageBox.Show("Hacen falta proveedores y piezas para crear una compra.", "Compra");
            return;
        }
        using var form = new CompraForm(_api, _proveedores, _piezasCache);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
        {
            await CargarComprasAsync();
            await CargarResumenAsync();
        }
    }

    private async Task RecibirAsync()
    {
        if (_gridCompras.CurrentRow?.Tag is not PurchaseOrderDto c)
        {
            MessageBox.Show("Selecciona una compra.", "Recepción");
            return;
        }
        if (c.Estado is "recibido" or "cancelado")
        {
            MessageBox.Show(
                c.Estado == "recibido"
                    ? "Esta compra ya se recibió (ALREADY_RECEIVED). El stock no se duplica."
                    : "La compra está cancelada.",
                "Recepción", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            return;
        }
        var resumen = string.Join("\n", c.Lineas.Select(l =>
            $"· {l.Pieza ?? l.Nombre}: pedido {l.Cantidad}, ya recibido {l.CantidadRecibida}"));
        if (MessageBox.Show(
                $"¿Recibir el resto pendiente de {c.Codigo}?\n\n{resumen}",
                "Recibir compra", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            return;
        try
        {
            // Sin body de líneas → la API recibe el resto pendiente de cada línea.
            var result = await _api.ReceivePurchaseOrderAsync(c.Id, null);
            MessageBox.Show(
                $"Estado: {result.Estado}\nStock actualizado en {result.StockActualizado.Count} pieza(s).",
                "Recepción", MessageBoxButtons.OK, MessageBoxIcon.Information);
            await CargarComprasAsync();
            await CargarPiezasAsync();
            await CargarResumenAsync();
        }
        catch (ApiException ex) when (ex.Code == "ALREADY_RECEIVED")
        {
            MessageBox.Show("Esta compra ya se recibió; el stock no se duplica (ALREADY_RECEIVED).",
                "Recepción", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            await CargarComprasAsync();
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task CancelarCompraAsync()
    {
        if (_gridCompras.CurrentRow?.Tag is not PurchaseOrderDto c)
        {
            MessageBox.Show("Selecciona una compra.", "Cancelar");
            return;
        }
        if (MessageBox.Show($"¿Cancelar {c.Codigo}?", "Cancelar compra",
                MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            return;
        try
        {
            await _api.CancelPurchaseOrderAsync(c.Id);
            await CargarComprasAsync();
            await CargarResumenAsync();
        }
        catch (ApiException ex) when (ex.Code is "ALREADY_RECEIVED" or "PURCHASE_CLOSED")
        {
            MessageBox.Show(ex.Message, "No se puede cancelar", MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}

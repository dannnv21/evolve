using System.Globalization;
using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Pedidos;

/// <summary>Editor sencillo de presupuesto: líneas de servicio o concepto libre (RF-30).</summary>
public sealed class PresupuestoForm : Form
{
    private readonly EvolveClient _api;
    private readonly int _orderId;
    private readonly DataGridView _grid = new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill
    };
    private readonly ComboBox _servicios = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 260 };
    private readonly TextBox _desc = new() { PlaceholderText = "Descripción (línea libre)", Width = 220 };
    private readonly NumericUpDown _cant = new() { Minimum = 0.01M, Maximum = 9999, DecimalPlaces = 2, Value = 1, Width = 70 };
    private readonly NumericUpDown _precio = new() { Minimum = 0, Maximum = 999999, DecimalPlaces = 2, Value = 0, Width = 90 };
    private readonly Label _total = new() { AutoSize = true, Font = Fuentes.Semibold(12), ForeColor = Colores.Texto };
    private readonly Label _status = new() { AutoSize = true, ForeColor = Colores.TextoSecundario };
    private readonly List<QuoteLineRequest> _lineas = [];

    public PresupuestoForm(EvolveClient api, int orderId)
    {
        _api = api;
        _orderId = orderId;
        Text = "Preparar presupuesto";
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(760, 480);
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        _grid.EnableHeadersVisualStyles = false;
        _grid.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario
        };
        _grid.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada
        };
        _grid.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Tipo", HeaderText = "Tipo", FillWeight = 60 },
            new DataGridViewTextBoxColumn { Name = "Desc", HeaderText = "Descripción", FillWeight = 160 },
            new DataGridViewTextBoxColumn { Name = "Cant", HeaderText = "Cant.", FillWeight = 50 },
            new DataGridViewTextBoxColumn { Name = "Precio", HeaderText = "P. unit.", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Imp", HeaderText = "Importe", FillWeight = 70 }
        );

        var top = new Panel { Dock = DockStyle.Top, Height = 90, Padding = new Padding(16) };
        var addServ = new Button { Text = "Añadir servicio", Width = 130, Height = 30, FlatStyle = FlatStyle.Flat, Left = 280, Top = 8 };
        addServ.BackColor = Colores.Acento; addServ.ForeColor = Color.White; addServ.FlatAppearance.BorderSize = 0;
        addServ.Click += (_, _) => AnadirServicio();
        var addLibre = new Button { Text = "Añadir línea libre", Width = 140, Height = 30, FlatStyle = FlatStyle.Flat, Left = 420, Top = 8 };
        addLibre.BackColor = Colores.SuperficieElevada; addLibre.ForeColor = Colores.Texto; addLibre.FlatAppearance.BorderSize = 0;
        addLibre.Click += (_, _) => AnadirLibre();
        var quitar = new Button { Text = "Quitar", Width = 80, Height = 30, FlatStyle = FlatStyle.Flat, Left = 570, Top = 8 };
        quitar.BackColor = Colores.Peligro; quitar.ForeColor = Color.White; quitar.FlatAppearance.BorderSize = 0;
        quitar.Click += (_, _) => QuitarSeleccionada();

        _servicios.Left = 16; _servicios.Top = 10;
        _desc.Left = 16; _desc.Top = 48;
        _cant.Left = 250; _cant.Top = 48;
        _precio.Left = 330; _precio.Top = 48;
        top.Controls.AddRange([_servicios, addServ, addLibre, quitar, _desc, _cant, _precio]);

        var bottom = new Panel { Dock = DockStyle.Bottom, Height = 70, Padding = new Padding(16) };
        var guardar = new Button { Text = "Guardar borrador", Width = 140, Height = 36, FlatStyle = FlatStyle.Flat, Left = 16, Top = 16 };
        guardar.BackColor = Colores.SuperficieElevada; guardar.ForeColor = Colores.Texto; guardar.FlatAppearance.BorderSize = 0;
        guardar.Click += async (_, _) => await GuardarAsync(enviar: false);
        var enviar = new Button { Text = "Guardar y enviar", Width = 150, Height = 36, FlatStyle = FlatStyle.Flat, Left = 170, Top = 16 };
        enviar.BackColor = Colores.Acento; enviar.ForeColor = Color.White; enviar.FlatAppearance.BorderSize = 0;
        enviar.Click += async (_, _) => await GuardarAsync(enviar: true);
        _total.Left = 360; _total.Top = 22;
        _status.Left = 520; _status.Top = 24;
        bottom.Controls.AddRange([guardar, enviar, _total, _status]);

        Controls.Add(_grid);
        Controls.Add(bottom);
        Controls.Add(top);

        Load += async (_, _) => await CargarServiciosAsync();
        ActualizarTotal();
    }

    private async Task CargarServiciosAsync()
    {
        try
        {
            var result = await _api.GetServicesAsync(activo: true);
            _servicios.Items.Clear();
            foreach (var s in result.Data)
                _servicios.Items.Add(s);
            _servicios.DisplayMember = nameof(ServiceListItemDto.Nombre);
            if (_servicios.Items.Count > 0) _servicios.SelectedIndex = 0;
        }
        catch (ApiException ex) { _status.Text = ex.Message; }
    }

    private void AnadirServicio()
    {
        if (_servicios.SelectedItem is not ServiceListItemDto s) return;
        decimal.TryParse(s.PrecioBase, NumberStyles.Any, CultureInfo.InvariantCulture, out var precio);
        _lineas.Add(new QuoteLineRequest
        {
            Tipo = "servicio",
            ServicioId = s.Id,
            Descripcion = s.Nombre,
            Cantidad = 1,
            PrecioUnitario = precio
        });
        RefrescarGrid();
    }

    private void AnadirLibre()
    {
        if (string.IsNullOrWhiteSpace(_desc.Text))
        {
            MessageBox.Show(this, "Indica una descripción.", "Línea libre");
            return;
        }
        _lineas.Add(new QuoteLineRequest
        {
            Tipo = "otro",
            Descripcion = _desc.Text.Trim(),
            Cantidad = _cant.Value,
            PrecioUnitario = _precio.Value
        });
        _desc.Clear();
        RefrescarGrid();
    }

    private void QuitarSeleccionada()
    {
        if (_grid.CurrentRow is null || _grid.CurrentRow.Index < 0 || _grid.CurrentRow.Index >= _lineas.Count) return;
        _lineas.RemoveAt(_grid.CurrentRow.Index);
        RefrescarGrid();
    }

    private void RefrescarGrid()
    {
        _grid.Rows.Clear();
        foreach (var l in _lineas)
        {
            var importe = (l.Cantidad) * (l.PrecioUnitario ?? 0);
            _grid.Rows.Add(l.Tipo, l.Descripcion, l.Cantidad.ToString("0.##"),
                (l.PrecioUnitario ?? 0).ToString("0.00"), importe.ToString("0.00"));
        }
        ActualizarTotal();
    }

    private void ActualizarTotal()
    {
        var base_ = _lineas.Sum(l => l.Cantidad * (l.PrecioUnitario ?? 0));
        var iva = Math.Round(base_ * 0.21m, 2);
        _total.Text = $"Base {base_:0.00} € + IVA {iva:0.00} € = {base_ + iva:0.00} €";
    }

    private async Task GuardarAsync(bool enviar)
    {
        if (_lineas.Count == 0)
        {
            MessageBox.Show(this, "Añade al menos una línea.", "Presupuesto vacío");
            return;
        }
        _status.Text = "Guardando…";
        try
        {
            await _api.SaveQuoteAsync(_orderId, _lineas);
            if (enviar)
                await _api.SendQuoteAsync(_orderId);
            DialogResult = DialogResult.OK;
            Close();
        }
        catch (ApiException ex)
        {
            _status.Text = "";
            MessageBox.Show(this, ex.Message, ex.Code ?? "Error");
        }
    }
}

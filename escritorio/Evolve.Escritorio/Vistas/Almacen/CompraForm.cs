using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Almacen;

public sealed class CompraForm : Form
{
    private readonly EvolveClient _api;
    private readonly List<SupplierDto> _proveedores;
    private readonly List<PartDto> _piezas;
    private readonly ComboBox _proveedor = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 260 };
    private readonly DateTimePicker _entrega = new() { Format = DateTimePickerFormat.Short, Width = 140, ShowCheckBox = true, Checked = true };
    private readonly TextBox _notas = new() { Width = 320 };
    private readonly ComboBox _pieza = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 260 };
    private readonly NumericUpDown _cant = new() { Minimum = 1, Maximum = 10000, Value = 1, Width = 80 };
    private readonly NumericUpDown _coste = new() { DecimalPlaces = 2, Maximum = 999999, Width = 100 };
    private readonly ListBox _lineas = new() { Width = 360, Height = 120 };
    private readonly List<PurchaseLineRequest> _lineasData = [];
    private readonly Button _guardar = new() { Text = "Crear compra", Width = 130, Height = 34, FlatStyle = FlatStyle.Flat };

    public CompraForm(EvolveClient api, List<SupplierDto> proveedores, List<PartDto> piezas)
    {
        _api = api;
        _proveedores = proveedores;
        _piezas = piezas;
        Text = "Nueva compra a proveedor";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(420, 440);
        MaximizeBox = MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        foreach (var s in proveedores) _proveedor.Items.Add($"{s.Id}. {s.Nombre}");
        if (_proveedor.Items.Count > 0) _proveedor.SelectedIndex = 0;
        foreach (var p in piezas) _pieza.Items.Add($"{p.Id}. {p.Referencia} · {p.Nombre}");
        if (_pieza.Items.Count > 0) _pieza.SelectedIndex = 0;
        _entrega.Value = DateTime.Today.AddDays(7);

        var y = 14;
        void Row(string label, Control c)
        {
            Controls.Add(new Label { Text = label, Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
            c.Left = 24; c.Top = y + 18; Controls.Add(c); y = c.Bottom + 8;
        }
        Row("Proveedor", _proveedor);
        Row("Entrega prevista", _entrega);
        Row("Notas", _notas);
        Row("Pieza", _pieza);

        Controls.Add(new Label { Text = "Cantidad", Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
        _cant.Left = 24; _cant.Top = y + 18;
        Controls.Add(_cant);
        Controls.Add(new Label { Text = "Coste unitario", Left = 120, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
        _coste.Left = 120; _coste.Top = y + 18;
        Controls.Add(_coste);
        var add = new Button
        {
            Text = "Añadir línea", Left = 240, Top = y + 16, Width = 100, Height = 28, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto
        };
        add.FlatAppearance.BorderSize = 0;
        add.Click += (_, _) =>
        {
            if (_pieza.SelectedIndex < 0) return;
            var part = _piezas[_pieza.SelectedIndex];
            var line = new PurchaseLineRequest
            {
                PiezaId = part.Id,
                Cantidad = (int)_cant.Value,
                CosteUnitario = _coste.Value
            };
            _lineasData.Add(line);
            _lineas.Items.Add($"{part.Referencia} × {line.Cantidad} @ {line.CosteUnitario:0.00} €");
        };
        Controls.Add(add);
        y = _cant.Bottom + 12;
        Controls.Add(new Label { Text = "Líneas", Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
        _lineas.Left = 24; _lineas.Top = y + 18;
        Controls.Add(_lineas);
        y = _lineas.Bottom + 12;

        _guardar.Left = 24; _guardar.Top = y;
        _guardar.BackColor = Colores.Acento; _guardar.ForeColor = Color.White; _guardar.FlatAppearance.BorderSize = 0;
        _guardar.Click += async (_, _) => await GuardarAsync();
        Controls.Add(_guardar);
        var cancel = new Button
        {
            Text = "Cerrar", Left = 170, Top = y, Width = 110, Height = 34, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto
        };
        cancel.FlatAppearance.BorderSize = 0;
        cancel.Click += (_, _) => DialogResult = DialogResult.Cancel;
        Controls.Add(cancel);
    }

    private async Task GuardarAsync()
    {
        if (_proveedor.SelectedIndex < 0 || _lineasData.Count == 0)
        {
            MessageBox.Show("Selecciona proveedor y al menos una línea.", "Compra");
            return;
        }
        _guardar.Enabled = false;
        try
        {
            var body = new PurchaseOrderCreateRequest
            {
                ProveedorId = _proveedores[_proveedor.SelectedIndex].Id,
                EntregaPrevista = _entrega.Checked ? DateOnly.FromDateTime(_entrega.Value) : null,
                Notas = string.IsNullOrWhiteSpace(_notas.Text) ? null : _notas.Text.Trim(),
                Estado = "pedido",
                Lineas = _lineasData
            };
            await _api.CreatePurchaseOrderAsync(body);
            DialogResult = DialogResult.OK;
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { _guardar.Enabled = true; }
    }
}

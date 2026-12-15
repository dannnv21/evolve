using Evolve.Escritorio.Api;
using Evolve.Escritorio.Dominio;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Almacen;

public sealed class PiezaForm : Form
{
    private readonly EvolveClient _api;
    private readonly PartDto? _existente;
    private readonly List<SupplierDto> _proveedores;
    private readonly TextBox _ref = new() { Width = 160 };
    private readonly TextBox _nombre = new() { Width = 280 };
    private readonly TextBox _marca = new() { Width = 160 };
    private readonly ComboBox _categoria = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 200 };
    private readonly ComboBox _proveedor = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 220 };
    private readonly NumericUpDown _precio = new() { DecimalPlaces = 2, Maximum = 999999, Width = 120 };
    private readonly NumericUpDown _coste = new() { DecimalPlaces = 2, Maximum = 999999, Width = 120 };
    private readonly NumericUpDown _stock = new() { Maximum = 100000, Width = 100 };
    private readonly NumericUpDown _minimo = new() { Maximum = 100000, Width = 100 };
    private readonly TextBox _ubicacion = new() { Width = 220 };
    private readonly Button _guardar = new() { Text = "Guardar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };

    public PiezaForm(EvolveClient api, List<SupplierDto> proveedores, PartDto? existente = null)
    {
        _api = api;
        _proveedores = proveedores;
        _existente = existente;
        Text = existente is null ? "Nueva pieza" : $"Editar · {existente.Referencia}";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(420, existente is null ? 460 : 420);
        MaximizeBox = MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        foreach (var c in CategoriasPiezaCatalogo.Todas)
            _categoria.Items.Add($"{c.Id}. {c.Nombre}");
        _proveedor.Items.Add("(sin proveedor)");
        foreach (var s in proveedores) _proveedor.Items.Add($"{s.Id}. {s.Nombre}");

        if (existente is null)
        {
            _categoria.SelectedIndex = 0;
            _proveedor.SelectedIndex = 0;
        }
        else
        {
            _ref.Text = existente.Referencia;
            _ref.ReadOnly = true;
            _nombre.Text = existente.Nombre;
            _marca.Text = existente.Marca ?? "";
            var ci = Array.FindIndex(CategoriasPiezaCatalogo.Todas, c => c.Id == existente.CategoriaId);
            _categoria.SelectedIndex = ci >= 0 ? ci : 0;
            if (existente.ProveedorId is int pid)
            {
                var si = proveedores.FindIndex(s => s.Id == pid);
                _proveedor.SelectedIndex = si >= 0 ? si + 1 : 0;
            }
            else _proveedor.SelectedIndex = 0;
            if (decimal.TryParse(existente.PrecioVenta?.Replace(',', '.'),
                    System.Globalization.NumberStyles.Any,
                    System.Globalization.CultureInfo.InvariantCulture, out var pv))
                _precio.Value = pv;
            if (decimal.TryParse(existente.Coste?.Replace(',', '.'),
                    System.Globalization.NumberStyles.Any,
                    System.Globalization.CultureInfo.InvariantCulture, out var co))
                _coste.Value = co;
            _minimo.Value = existente.StockMinimo;
            _ubicacion.Text = existente.Ubicacion ?? "";
            _stock.Enabled = false;
        }

        var y = 14;
        void Row(string label, Control c, bool show = true)
        {
            if (!show) return;
            Controls.Add(new Label { Text = label, Left = 24, Top = y, AutoSize = true, ForeColor = Colores.TextoSecundario });
            c.Left = 24; c.Top = y + 18; Controls.Add(c); y = c.Bottom + 8;
        }
        Row("Referencia", _ref);
        Row("Nombre", _nombre);
        Row("Marca", _marca);
        Row("Categoría", _categoria);
        Row("Proveedor", _proveedor);
        Row("Precio venta", _precio);
        Row("Coste", _coste);
        Row("Stock inicial", _stock, existente is null);
        Row("Stock mínimo", _minimo);
        Row("Ubicación", _ubicacion);

        _guardar.Left = 24; _guardar.Top = y + 6;
        _guardar.BackColor = Colores.Acento; _guardar.ForeColor = Color.White; _guardar.FlatAppearance.BorderSize = 0;
        _guardar.Click += async (_, _) => await GuardarAsync();
        Controls.Add(_guardar);
        var cancel = new Button
        {
            Text = "Cerrar", Left = 150, Top = _guardar.Top, Width = 110, Height = 34, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto
        };
        cancel.FlatAppearance.BorderSize = 0;
        cancel.Click += (_, _) => DialogResult = DialogResult.Cancel;
        Controls.Add(cancel);
    }

    private async Task GuardarAsync()
    {
        if (string.IsNullOrWhiteSpace(_nombre.Text) || (_existente is null && string.IsNullOrWhiteSpace(_ref.Text)))
        {
            MessageBox.Show("Referencia y nombre son obligatorios.", "Pieza");
            return;
        }
        _guardar.Enabled = false;
        try
        {
            if (_existente is null)
            {
                var body = new PartCreateRequest
                {
                    Referencia = _ref.Text.Trim().ToUpperInvariant(),
                    Nombre = _nombre.Text.Trim(),
                    Marca = string.IsNullOrWhiteSpace(_marca.Text) ? null : _marca.Text.Trim(),
                    CategoriaId = CategoriasPiezaCatalogo.Todas[_categoria.SelectedIndex].Id,
                    ProveedorId = _proveedor.SelectedIndex <= 0 ? null : _proveedores[_proveedor.SelectedIndex - 1].Id,
                    PrecioVenta = _precio.Value,
                    Coste = _coste.Value,
                    Stock = (int)_stock.Value,
                    StockMinimo = (int)_minimo.Value,
                    Ubicacion = string.IsNullOrWhiteSpace(_ubicacion.Text) ? null : _ubicacion.Text.Trim()
                };
                await _api.CreatePartAsync(body);
            }
            else
            {
                var body = new PartUpdateRequest
                {
                    Nombre = _nombre.Text.Trim(),
                    Marca = string.IsNullOrWhiteSpace(_marca.Text) ? null : _marca.Text.Trim(),
                    CategoriaId = CategoriasPiezaCatalogo.Todas[_categoria.SelectedIndex].Id,
                    ProveedorId = _proveedor.SelectedIndex <= 0 ? null : _proveedores[_proveedor.SelectedIndex - 1].Id,
                    PrecioVenta = _precio.Value,
                    Coste = _coste.Value,
                    StockMinimo = (int)_minimo.Value,
                    Ubicacion = string.IsNullOrWhiteSpace(_ubicacion.Text) ? null : _ubicacion.Text.Trim()
                };
                await _api.UpdatePartAsync(_existente.Id, body);
            }
            DialogResult = DialogResult.OK;
        }
        catch (ApiException ex) when (ex.Code == "PART_EXISTS")
        {
            MessageBox.Show(ex.Message, "Referencia duplicada", MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { _guardar.Enabled = true; }
    }
}

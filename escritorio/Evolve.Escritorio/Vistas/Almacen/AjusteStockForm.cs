using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Almacen;

public sealed class AjusteStockForm : Form
{
    private readonly EvolveClient _api;
    private readonly PartDto _pieza;
    private readonly NumericUpDown _cantidad = new()
    {
        Minimum = -10000, Maximum = 10000, Value = 1, Width = 120
    };
    private readonly TextBox _motivo = new() { Width = 320, PlaceholderText = "Motivo del ajuste" };
    private readonly Button _ok = new() { Text = "Aplicar", Width = 110, Height = 34, FlatStyle = FlatStyle.Flat };

    public AjusteStockForm(EvolveClient api, PartDto pieza)
    {
        _api = api;
        _pieza = pieza;
        Text = $"Ajuste de stock · {pieza.Referencia}";
        FormBorderStyle = FormBorderStyle.FixedDialog;
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(380, 200);
        MaximizeBox = MinimizeBox = false;
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        Controls.Add(new Label
        {
            Text = $"{pieza.Nombre} · stock actual: {pieza.Stock} (mín. {pieza.StockMinimo})",
            Left = 24, Top = 16, AutoSize = true, ForeColor = Colores.TextoSecundario, MaximumSize = new Size(330, 0)
        });
        Controls.Add(new Label { Text = "Cantidad (+ entrada / − salida)", Left = 24, Top = 52, AutoSize = true, ForeColor = Colores.TextoSecundario });
        _cantidad.Left = 24; _cantidad.Top = 72;
        Controls.Add(_cantidad);
        Controls.Add(new Label { Text = "Motivo", Left = 24, Top = 108, AutoSize = true, ForeColor = Colores.TextoSecundario });
        _motivo.Left = 24; _motivo.Top = 128;
        Controls.Add(_motivo);

        _ok.Left = 24; _ok.Top = 162;
        _ok.BackColor = Colores.Acento; _ok.ForeColor = Color.White; _ok.FlatAppearance.BorderSize = 0;
        _ok.Click += async (_, _) => await AplicarAsync();
        Controls.Add(_ok);
        var cancel = new Button
        {
            Text = "Cerrar", Left = 150, Top = 162, Width = 110, Height = 34, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto
        };
        cancel.FlatAppearance.BorderSize = 0;
        cancel.Click += (_, _) => DialogResult = DialogResult.Cancel;
        Controls.Add(cancel);
    }

    private async Task AplicarAsync()
    {
        if (_cantidad.Value == 0)
        {
            MessageBox.Show("La cantidad no puede ser 0.", "Ajuste");
            return;
        }
        if (string.IsNullOrWhiteSpace(_motivo.Text))
        {
            MessageBox.Show("Indica el motivo del ajuste (el stock solo cambia por movimientos).", "Ajuste");
            return;
        }
        _ok.Enabled = false;
        try
        {
            var result = await _api.AdjustPartStockAsync(_pieza.Id, (int)_cantidad.Value, _motivo.Text.Trim());
            MessageBox.Show($"Stock actualizado: {result.Stock}", "Ajuste", MessageBoxButtons.OK, MessageBoxIcon.Information);
            DialogResult = DialogResult.OK;
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { _ok.Enabled = true; }
    }
}

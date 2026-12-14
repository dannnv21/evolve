using Evolve.Escritorio.Api;
using Evolve.Escritorio.Dominio;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Pedidos;

/// <summary>
/// Detalle de pedido: aceptar/rechazar solicitud, presupuesto, responsable y cambio de estado
/// (RF-29, RF-30, RF-31, RF-32).
/// </summary>
public sealed class DetallePedidoForm : Form
{
    private readonly EvolveClient _api;
    private readonly int _orderId;
    private readonly bool _puedeEditar;
    private AdminOrderDetailDto? _order;

    private readonly Label _titulo = new() { AutoSize = true, Font = Fuentes.Semibold(16), ForeColor = Colores.Texto };
    private readonly Label _estado = new() { AutoSize = true, Font = Fuentes.Semibold(11) };
    private readonly Label _info = new()
    {
        AutoSize = false, Width = 640, Height = 160, ForeColor = Colores.TextoSecundario,
        Font = Fuentes.Regular(10)
    };
    private readonly FlowLayoutPanel _acciones = new()
    {
        FlowDirection = FlowDirection.LeftToRight, WrapContents = true, AutoSize = true, Width = 640
    };
    private readonly ComboBox _nuevoEstado = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 180 };
    private readonly TextBox _nota = new() { PlaceholderText = "Nota (opcional)", Width = 220 };
    private readonly ComboBox _empleado = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 220 };
    private readonly Label _status = new() { AutoSize = true, ForeColor = Colores.TextoSecundario };

    public DetallePedidoForm(EvolveClient api, int orderId, bool puedeEditar)
    {
        _api = api;
        _orderId = orderId;
        _puedeEditar = puedeEditar;

        Text = "Detalle del pedido";
        StartPosition = FormStartPosition.CenterParent;
        ClientSize = new Size(700, 520);
        MinimumSize = new Size(700, 480);
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        var panel = new Panel { Dock = DockStyle.Fill, Padding = new Padding(28) };
        _titulo.Location = new Point(0, 0);
        _estado.Location = new Point(0, 36);
        _info.Location = new Point(0, 70);
        _acciones.Location = new Point(0, 250);
        _status.Location = new Point(0, 430);

        panel.Controls.AddRange([_titulo, _estado, _info, _acciones, _status]);
        Controls.Add(panel);

        Load += async (_, _) => await CargarAsync();
    }

    private async Task CargarAsync()
    {
        _status.Text = "Cargando…";
        _acciones.Controls.Clear();
        try
        {
            _order = await _api.GetOrderAsync(_orderId);
            Pintar();
            await CargarEmpleadosAsync();
            _status.Text = "";
        }
        catch (ApiException ex) { _status.Text = ex.Message; }
        catch (Exception ex) { _status.Text = ex.Message; }
    }

    private void Pintar()
    {
        if (_order is null) return;
        var o = _order;
        _titulo.Text = $"{o.Codigo}";
        _estado.Text = EstadoPedidoUi.Etiqueta(o.Estado);
        _estado.ForeColor = EstadoPedidoUi.Tono(o.Estado);

        var veh = o.Vehiculo is null ? "—"
            : $"{o.Vehiculo.Marca} {o.Vehiculo.Modelo} {o.Vehiculo.Variante} · {o.Vehiculo.Matricula} ({o.Vehiculo.Anio})";
        var mods = o.Modificaciones.Count == 0 ? "—"
            : string.Join(", ", o.Modificaciones.Select(m => m.Nombre ?? m.Tipo + (string.IsNullOrWhiteSpace(m.Detalle) ? "" : $": {m.Detalle}")));
        var presup = o.Presupuestos.LastOrDefault() ?? (o.Presupuesto is null ? null : null);
        var presupTxt = o.Presupuesto is null ? "Sin presupuesto"
            : $"#{o.Presupuesto.Numero} · {o.Presupuesto.Estado} · {o.Presupuesto.Total} €";

        _info.Text =
            $"Cliente: {o.Cliente?.Nombre}\n" +
            $"Email: {o.Cliente?.Email}  ·  Tel: {o.Cliente?.Telefono}\n" +
            $"Vehículo: {veh}\n" +
            $"Modificaciones: {mods}\n" +
            $"Fecha preferida: {o.FechaPreferida?.ToString("dd/MM/yyyy") ?? "—"}\n" +
            $"Responsable: {o.Responsable?.Nombre ?? "Sin asignar"}\n" +
            $"Presupuesto: {presupTxt}\n" +
            $"Progreso: {o.Progreso} %";

        if (!_puedeEditar)
        {
            _acciones.Controls.Add(Hint("Solo lectura (sin permiso de edición)."));
            return;
        }

        if (o.Estado.Equals("solicitado", StringComparison.OrdinalIgnoreCase))
        {
            // RF-29: aceptar solicitud = viable para presupuestar (el estado sigue en "solicitado").
            // El estado "aceptado" solo llega cuando el cliente acepta el presupuesto (RF-14).
            _acciones.Controls.Add(Hint("Solicitud pendiente: el taller puede marcarla como viable, rechazarla o enviar presupuesto."));
            _acciones.Controls.Add(ActionBtn("Marcar viable (preparar presupuesto)", Colores.Acento, async () =>
            {
                await _api.AcceptOrderAsync(_orderId);
                MessageBox.Show(this,
                    "Solicitud marcada como viable. El pedido sigue en «solicitado» hasta que envíes el presupuesto.\n" +
                    "Cuando el cliente acepte el presupuesto pasará a «aceptado».",
                    "RF-29 · Solicitud aceptada por el taller");
                await CargarAsync();
            }));
            _acciones.Controls.Add(ActionBtn("Rechazar solicitud…", Colores.Peligro, async () =>
            {
                var motivo = PromptMotivo();
                if (motivo is null) return;
                await _api.RejectOrderAsync(_orderId, motivo);
                await CargarAsync();
            }));
            _acciones.Controls.Add(ActionBtn("Editar y enviar presupuesto…", Colores.SuperficieElevada, async () =>
            {
                using var form = new PresupuestoForm(_api, _orderId);
                if (form.ShowDialog(this) == DialogResult.OK) await CargarAsync();
            }));
        }

        // Asignar responsable
        var assignPanel = new FlowLayoutPanel { AutoSize = true, FlowDirection = FlowDirection.LeftToRight, Margin = new Padding(0, 8, 0, 0) };
        assignPanel.Controls.Add(new Label { Text = "Responsable:", AutoSize = true, ForeColor = Colores.TextoSecundario, Margin = new Padding(0, 8, 8, 0) });
        assignPanel.Controls.Add(_empleado);
        assignPanel.Controls.Add(ActionBtn("Asignar", Colores.SuperficieElevada, async () =>
        {
            if (_empleado.SelectedItem is not EmployeeListItemDto emp)
            {
                MessageBox.Show(this, "Elige un empleado disponible.", "Responsable");
                return;
            }
            try
            {
                await _api.AssignOrderAsync(_orderId, emp.Id);
                await CargarAsync();
            }
            catch (ApiException ex) { MessageBox.Show(this, ex.Message, ex.Code ?? "Error"); }
        }));
        _acciones.Controls.Add(assignPanel);

        // Cambio de estado
        var trans = EstadoPedidoUi.TransicionesDesde(o.Estado);
        if (trans.Count > 0)
        {
            _nuevoEstado.Items.Clear();
            foreach (var e in trans)
                _nuevoEstado.Items.Add(new EstadoItem(e, EstadoPedidoUi.Etiqueta(e)));
            if (_nuevoEstado.Items.Count > 0) _nuevoEstado.SelectedIndex = 0;

            var statusPanel = new FlowLayoutPanel { AutoSize = true, FlowDirection = FlowDirection.LeftToRight, Margin = new Padding(0, 8, 0, 0) };
            statusPanel.Controls.Add(new Label { Text = "Nuevo estado:", AutoSize = true, ForeColor = Colores.TextoSecundario, Margin = new Padding(0, 8, 8, 0) });
            statusPanel.Controls.Add(_nuevoEstado);
            statusPanel.Controls.Add(_nota);
            statusPanel.Controls.Add(ActionBtn("Cambiar estado", Colores.Acento, async () =>
            {
                if (_nuevoEstado.SelectedItem is not EstadoItem item) return;
                try
                {
                    await _api.ChangeOrderStatusAsync(_orderId, item.Codigo, nota: string.IsNullOrWhiteSpace(_nota.Text) ? null : _nota.Text.Trim());
                    await CargarAsync();
                }
                catch (ApiException ex) { MessageBox.Show(this, ex.Message, ex.Code ?? "Error"); }
            }));
            _acciones.Controls.Add(statusPanel);
        }
    }

    private async Task CargarEmpleadosAsync()
    {
        _empleado.Items.Clear();
        try
        {
            var result = await _api.GetEmployeesAsync("disponible");
            foreach (var e in result.Data)
                _empleado.Items.Add(e);
            _empleado.DisplayMember = nameof(EmployeeListItemDto.Nombre);
            if (_empleado.Items.Count > 0) _empleado.SelectedIndex = 0;
        }
        catch (ApiException)
        {
            // Sin permiso de equipo: se puede seguir trabajando el resto.
            _empleado.Items.Add(new EmployeeListItemDto { Id = 0, Nombre = "(Sin acceso a equipo)" });
            _empleado.DisplayMember = nameof(EmployeeListItemDto.Nombre);
            _empleado.SelectedIndex = 0;
        }
    }

    private string? PromptMotivo()
    {
        using var dlg = new Form
        {
            Text = "Motivo del rechazo",
            StartPosition = FormStartPosition.CenterParent,
            ClientSize = new Size(420, 180),
            BackColor = Colores.Fondo,
            ForeColor = Colores.Texto,
            FormBorderStyle = FormBorderStyle.FixedDialog,
            MaximizeBox = false,
            MinimizeBox = false
        };
        var tb = new TextBox
        {
            Multiline = true, Width = 360, Height = 80, Left = 30, Top = 20,
            BackColor = Colores.Superficie, ForeColor = Colores.Texto
        };
        var ok = new Button { Text = "Rechazar", Left = 200, Top = 120, Width = 90, DialogResult = DialogResult.OK };
        var cancel = new Button { Text = "Cancelar", Left = 300, Top = 120, Width = 90, DialogResult = DialogResult.Cancel };
        dlg.Controls.AddRange([tb, ok, cancel]);
        dlg.AcceptButton = ok;
        dlg.CancelButton = cancel;
        return dlg.ShowDialog(this) == DialogResult.OK && !string.IsNullOrWhiteSpace(tb.Text) ? tb.Text.Trim() : null;
    }

    private static Button ActionBtn(string text, Color bg, Func<Task> onClick)
    {
        var btn = new Button
        {
            Text = text, AutoSize = true, Height = 36, FlatStyle = FlatStyle.Flat,
            BackColor = bg, ForeColor = Color.White, Margin = new Padding(0, 4, 8, 4),
            Padding = new Padding(12, 0, 12, 0)
        };
        btn.FlatAppearance.BorderSize = 0;
        btn.Click += async (_, _) =>
        {
            btn.Enabled = false;
            try { await onClick(); }
            catch (ApiException ex) { MessageBox.Show(ex.Message, ex.Code ?? "Error"); }
            finally { btn.Enabled = true; }
        };
        return btn;
    }

    private static Label Hint(string text) => new()
    {
        Text = text, AutoSize = true, ForeColor = Colores.TextoSecundario, Margin = new Padding(0, 8, 0, 0)
    };

    private sealed record EstadoItem(string Codigo, string Etiqueta)
    {
        public override string ToString() => Etiqueta;
    }
}

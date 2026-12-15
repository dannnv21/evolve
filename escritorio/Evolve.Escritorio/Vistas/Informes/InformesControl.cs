using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Informes;

/// <summary>Generación y descarga de informes CSV (RF-38).</summary>
public sealed class InformesControl : UserControl
{
    private static readonly string[] Tipos = ["rendimiento", "facturacion", "almacen", "valoraciones"];

    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private readonly Label _stats = new()
    {
        Dock = DockStyle.Top, Height = 48, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(9)
    };
    private readonly ComboBox _tipo = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 140, Height = 32 };
    private readonly TextBox _nombre = new() { PlaceholderText = "Nombre del informe", Width = 200, Height = 32 };
    private readonly DateTimePicker _desde = new() { Format = DateTimePickerFormat.Short, Width = 120 };
    private readonly DateTimePicker _hasta = new() { Format = DateTimePickerFormat.Short, Width = 120 };
    private readonly Button _generar = new() { Text = "Generar CSV", Width = 120, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _descargar = new() { Text = "Descargar", Width = 110, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _eliminar = new() { Text = "Eliminar", Width = 100, Height = 32, FlatStyle = FlatStyle.Flat };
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

    public InformesControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        _tipo.Items.AddRange(Tipos);
        _tipo.SelectedIndex = 0;
        _desde.Value = DateTime.Today.AddMonths(-1);
        _hasta.Value = DateTime.Today;
        _nombre.Text = $"informe-{DateTime.Today:yyyyMMdd}";

        StyleBtn(_refrescar);
        StyleBtn(_descargar);
        _generar.FlatAppearance.BorderSize = 0;
        _generar.BackColor = Colores.Acento;
        _generar.ForeColor = Color.White;
        _generar.Enabled = _puedeEditar;
        _eliminar.FlatAppearance.BorderSize = 0;
        _eliminar.BackColor = Colores.SuperficieElevada;
        _eliminar.ForeColor = Colores.Peligro;
        _eliminar.Enabled = _puedeEditar;

        var bar = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 4, 0, 4)
        };
        foreach (var c in new Control[] { _tipo, _nombre, _desde, _hasta, _generar, _descargar, _eliminar, _refrescar })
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
            new DataGridViewTextBoxColumn { Name = "Nombre", HeaderText = "Nombre", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Tipo", HeaderText = "Tipo", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Formato", HeaderText = "Formato", FillWeight = 60 },
            new DataGridViewTextBoxColumn { Name = "Periodo", HeaderText = "Periodo", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Creado", HeaderText = "Creado", FillWeight = 110 }
        );

        Controls.Add(_grid);
        Controls.Add(_status);
        Controls.Add(bar);
        Controls.Add(_stats);

        _refrescar.Click += async (_, _) => { await CargarStatsAsync(); await CargarAsync(); };
        _generar.Click += async (_, _) => await GenerarAsync();
        _descargar.Click += async (_, _) => await DescargarAsync();
        _eliminar.Click += async (_, _) => await EliminarAsync();
        _grid.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex >= 0) await DescargarAsync();
        };

        Load += async (_, _) =>
        {
            await CargarStatsAsync();
            await CargarAsync();
        };
    }

    private static void StyleBtn(Button b)
    {
        b.FlatStyle = FlatStyle.Flat;
        b.FlatAppearance.BorderSize = 0;
        b.BackColor = Colores.SuperficieElevada;
        b.ForeColor = Colores.Texto;
    }

    private async Task CargarStatsAsync()
    {
        try
        {
            var s = await _api.GetReportStatsAsync(6);
            var sat = s.Satisfaccion?.Media is double m ? $"{m:0.0}★ ({s.Satisfaccion.Valoraciones})" : "—";
            _stats.Text =
                $"Últimos 6 meses · Tiempo medio: {s.TiempoMedioDias?.ToString("0.0") ?? "—"} días  ·  " +
                $"Satisfacción: {sat}  ·  Facturación: {s.FacturacionEstimada ?? "0"} €  ·  Ticket medio: {s.TicketMedio ?? "0"} €";
        }
        catch (Exception ex)
        {
            _stats.Text = $"No se pudieron cargar las métricas: {ex.Message}";
        }
    }

    private async Task CargarAsync()
    {
        _status.Text = "Cargando informes…";
        _grid.Rows.Clear();
        try
        {
            var result = await _api.GetReportsAsync();
            foreach (var r in result.Data)
            {
                var periodo = $"{r.PeriodoInicio:dd/MM/yyyy} – {r.PeriodoFin:dd/MM/yyyy}";
                var idx = _grid.Rows.Add(
                    r.Nombre, r.Tipo, r.Formato.ToUpperInvariant(), periodo,
                    r.CreadoEn?.ToString("dd/MM/yyyy HH:mm") ?? "—"
                );
                _grid.Rows[idx].Tag = r;
            }
            _status.Text = $"{result.Total} informe(s)";
        }
        catch (Exception ex)
        {
            _status.Text = $"Error: {ex.Message}";
        }
    }

    private async Task GenerarAsync()
    {
        if (string.IsNullOrWhiteSpace(_nombre.Text))
        {
            MessageBox.Show("Indica un nombre para el informe.", "Informes");
            return;
        }
        if (_hasta.Value.Date < _desde.Value.Date)
        {
            MessageBox.Show("El fin del periodo no puede ser anterior al inicio.", "Informes");
            return;
        }
        _generar.Enabled = false;
        try
        {
            var body = new ReportCreateRequest
            {
                Tipo = _tipo.SelectedItem?.ToString() ?? "rendimiento",
                Formato = "csv",
                Nombre = _nombre.Text.Trim(),
                PeriodoInicio = DateOnly.FromDateTime(_desde.Value),
                PeriodoFin = DateOnly.FromDateTime(_hasta.Value)
            };
            var created = await _api.CreateReportAsync(body);
            MessageBox.Show(
                $"Informe «{created.Nombre}» generado ({created.Filas ?? 0} filas). Ya puedes descargarlo.",
                "Informe CSV", MessageBoxButtons.OK, MessageBoxIcon.Information);
            await CargarAsync();
        }
        catch (ApiException ex) when (ex.Code == "FORMAT_NOT_AVAILABLE")
        {
            MessageBox.Show("De momento solo se generan informes en CSV.", "Formato",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { _generar.Enabled = _puedeEditar; }
    }

    private async Task DescargarAsync()
    {
        if (_grid.CurrentRow?.Tag is not ReportListItemDto r)
        {
            MessageBox.Show("Selecciona un informe.", "Descarga");
            return;
        }
        using var dlg = new SaveFileDialog
        {
            Filter = "CSV (*.csv)|*.csv",
            FileName = $"{r.Nombre}.csv",
            Title = "Guardar informe"
        };
        if (dlg.ShowDialog(FindForm()) != DialogResult.OK) return;
        try
        {
            var (content, _) = await _api.DownloadReportAsync(r.Id);
            await File.WriteAllBytesAsync(dlg.FileName, content);
            _status.Text = $"Descargado: {dlg.FileName}";
            MessageBox.Show("Informe guardado correctamente.", "Descarga",
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error al descargar", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task EliminarAsync()
    {
        if (_grid.CurrentRow?.Tag is not ReportListItemDto r) return;
        if (MessageBox.Show($"¿Eliminar el informe «{r.Nombre}»?", "Eliminar",
                MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            return;
        try
        {
            await _api.DeleteReportAsync(r.Id);
            await CargarAsync();
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}

using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Cuentas;

/// <summary>Cuentas y roles: crear, editar, activar/desactivar, reset password (RF-36).</summary>
public sealed class CuentasControl : UserControl
{
    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private readonly ComboBox _filtroRol = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 140, Height = 32 };
    private readonly ComboBox _filtroActivo = new() { DropDownStyle = ComboBoxStyle.DropDownList, Width = 120, Height = 32 };
    private readonly TextBox _buscar = new() { PlaceholderText = "Buscar…", Width = 180, Height = 32 };
    private readonly Button _nuevo = new() { Text = "Nueva cuenta", Width = 120, Height = 32, FlatStyle = FlatStyle.Flat };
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

    public CuentasControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        _filtroRol.Items.AddRange(["Todos los roles", "admin", "jefe_taller", "empleado", "cliente"]);
        _filtroRol.SelectedIndex = 0;
        _filtroActivo.Items.AddRange(["Todos", "Activos", "Inactivos"]);
        _filtroActivo.SelectedIndex = 0;

        Estilo(_refrescar);
        _nuevo.FlatAppearance.BorderSize = 0;
        _nuevo.BackColor = Colores.Acento;
        _nuevo.ForeColor = Color.White;
        _nuevo.Enabled = _puedeEditar;

        var bar = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 44, FlowDirection = FlowDirection.LeftToRight, Padding = new Padding(0, 4, 0, 4)
        };
        foreach (var c in new Control[] { _filtroRol, _filtroActivo, _buscar, _nuevo, _refrescar })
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
            new DataGridViewTextBoxColumn { Name = "Usuario", HeaderText = "Usuario", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Email", HeaderText = "Email", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Rol", HeaderText = "Rol", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Activo", HeaderText = "Activo", FillWeight = 60 },
            new DataGridViewTextBoxColumn { Name = "Ultimo", HeaderText = "Último acceso", FillWeight = 110 }
        );

        Controls.Add(_grid);
        Controls.Add(_status);
        Controls.Add(bar);

        _refrescar.Click += async (_, _) => await CargarAsync();
        _filtroRol.SelectedIndexChanged += async (_, _) => await CargarAsync();
        _filtroActivo.SelectedIndexChanged += async (_, _) => await CargarAsync();
        _buscar.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; await CargarAsync(); }
        };
        _nuevo.Click += async (_, _) => await AbrirFormAsync(null);
        _grid.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex >= 0 && _grid.Rows[e.RowIndex].Tag is AdminUserDto u)
                await AbrirFormAsync(u);
        };

        var ctx = new ContextMenuStrip();
        ctx.Items.Add("Editar", null, async (_, _) =>
        {
            if (_grid.CurrentRow?.Tag is AdminUserDto u) await AbrirFormAsync(u);
        });
        if (_puedeEditar)
        {
            ctx.Items.Add("Activar / desactivar", null, async (_, _) =>
            {
                if (_grid.CurrentRow?.Tag is AdminUserDto u) await ToggleActivoAsync(u);
            });
            ctx.Items.Add("Restablecer contraseña", null, async (_, _) =>
            {
                if (_grid.CurrentRow?.Tag is AdminUserDto u) await ResetPasswordAsync(u);
            });
            ctx.Items.Add("Eliminar cuenta", null, async (_, _) =>
            {
                if (_grid.CurrentRow?.Tag is AdminUserDto u) await EliminarAsync(u);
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
        _status.Text = "Cargando cuentas…";
        _grid.Rows.Clear();
        try
        {
            string? rol = _filtroRol.SelectedIndex <= 0 ? null : _filtroRol.SelectedItem?.ToString();
            bool? activo = _filtroActivo.SelectedIndex switch
            {
                1 => true,
                2 => false,
                _ => null
            };
            var q = string.IsNullOrWhiteSpace(_buscar.Text) ? null : _buscar.Text.Trim();
            var result = await _api.GetUsersAsync(rol, activo, q, limit: 100);
            foreach (var u in result.Data)
            {
                var idx = _grid.Rows.Add(
                    $"{u.Nombre} {u.Apellidos}",
                    u.NombreUsuario ?? "—",
                    u.Email,
                    u.Rol.Replace('_', ' '),
                    u.Activo ? "Sí" : "No",
                    u.UltimoAcceso?.ToString("dd/MM/yyyy HH:mm") ?? "—"
                );
                _grid.Rows[idx].Tag = u;
                if (!u.Activo)
                    _grid.Rows[idx].DefaultCellStyle.ForeColor = Colores.TextoSecundario;
            }
            _status.Text = $"{result.Total} cuenta(s)";
        }
        catch (Exception ex)
        {
            _status.Text = $"Error: {ex.Message}";
        }
    }

    private async Task AbrirFormAsync(AdminUserDto? user)
    {
        if (!_puedeEditar && user is null) return;
        using var form = new CuentaForm(_api, user);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
            await CargarAsync();
    }

    private async Task ToggleActivoAsync(AdminUserDto user)
    {
        var nuevo = !user.Activo;
        var msg = nuevo
            ? $"¿Activar la cuenta de {user.Nombre} {user.Apellidos}?"
            : $"¿Desactivar la cuenta de {user.Nombre} {user.Apellidos}?";
        if (MessageBox.Show(msg, "Estado de cuenta", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            return;
        try
        {
            await _api.SetUserStatusAsync(user.Id, nuevo);
            await CargarAsync();
        }
        catch (ApiException ex) when (ex.Code == "LAST_ADMIN")
        {
            MessageBox.Show("No puedes desactivar al último administrador (LAST_ADMIN).", "Cuentas",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task ResetPasswordAsync(AdminUserDto user)
    {
        if (MessageBox.Show(
                $"¿Generar una contraseña temporal para {user.Nombre} {user.Apellidos}?",
                "Restablecer contraseña", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            return;
        try
        {
            var result = await _api.ResetUserPasswordAsync(user.Id);
            MessageBox.Show(
                $"Contraseña temporal:\n\n{result.PasswordTemporal}\n\nEl usuario deberá cambiarla en el próximo acceso.",
                "Contraseña generada", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task EliminarAsync(AdminUserDto user)
    {
        if (MessageBox.Show(
                $"¿Eliminar (desactivar) la cuenta de {user.Nombre} {user.Apellidos}?",
                "Eliminar cuenta", MessageBoxButtons.YesNo, MessageBoxIcon.Warning) != DialogResult.Yes)
            return;
        try
        {
            await _api.DeleteUserAsync(user.Id);
            await CargarAsync();
        }
        catch (ApiException ex) when (ex.Code is "LAST_ADMIN" or "SELF_DELETE")
        {
            MessageBox.Show(ex.Message + $" ({ex.Code})", "Operación bloqueada",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}

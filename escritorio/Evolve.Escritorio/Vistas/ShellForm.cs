using Evolve.Escritorio.Api;
using Evolve.Escritorio.Servicios;
using Evolve.Escritorio.Tema;
using Evolve.Escritorio.Vistas.Almacen;
using Evolve.Escritorio.Vistas.Configuracion;
using Evolve.Escritorio.Vistas.Informes;
using Evolve.Escritorio.Vistas.Calendario;
using Evolve.Escritorio.Vistas.Cuentas;
using Evolve.Escritorio.Vistas.Equipo;
using Evolve.Escritorio.Vistas.Pedidos;

namespace Evolve.Escritorio.Vistas;

public sealed class ShellForm : Form
{
    private readonly EvolveClient _api;
    private readonly Panel _content = new() { Dock = DockStyle.Fill, BackColor = Colores.Fondo, Padding = new Padding(32) };
    private readonly Label _sectionTitle = new() { Text = "Inicio", AutoSize = true, Font = Fuentes.Semibold(20), ForeColor = Colores.Texto };
    private readonly List<Button> _navButtons = [];
    private readonly Dictionary<string, PermissionFlags> _navPermissions;
    private readonly bool _puedeEditarPedidos;
    private readonly bool _puedeEditarCalendario;
    private readonly bool _puedeEditarEquipo;
    private readonly bool _puedeEditarCuentas;
    private readonly bool _puedeEditarAlmacen;
    private readonly bool _puedeEditarInformes;
    private readonly bool _puedeEditarConfiguracion;

    public ShellForm(EvolveClient api, UserDto user, Dictionary<string, PermissionFlags> permissions)
    {
        _api = api;
        _navPermissions = permissions;
        _puedeEditarPedidos = permissions.TryGetValue("pedidos", out var p) && p.PuedeEditar;
        _puedeEditarCalendario = permissions.TryGetValue("calendario", out var c) && c.PuedeEditar;
        _puedeEditarEquipo = permissions.TryGetValue("equipo", out var e) && e.PuedeEditar;
        _puedeEditarCuentas = permissions.TryGetValue("cuentas", out var cu) && cu.PuedeEditar;
        _puedeEditarAlmacen = permissions.TryGetValue("almacen", out var al) && al.PuedeEditar;
        _puedeEditarInformes = permissions.TryGetValue("informes", out var inf) && inf.PuedeEditar;
        _puedeEditarConfiguracion = permissions.TryGetValue("configuracion", out var cfg) && cfg.PuedeEditar;
        Text = "EVOLVE · Panel de taller";
        StartPosition = FormStartPosition.CenterScreen;
        ClientSize = new Size(1280, 800);
        MinimumSize = new Size(1280, 700);
        BackColor = Colores.Fondo;
        ForeColor = Colores.Texto;
        Font = Fuentes.Regular(10);

        var sidebar = new Panel { Dock = DockStyle.Left, Width = 248, BackColor = Colores.Superficie, Padding = new Padding(16, 22, 16, 16) };
        var brand = new Label { Text = "EVOLVE", Font = Fuentes.Semibold(22), ForeColor = Colores.Texto, AutoSize = true, Left = 18, Top = 18 };
        var caption = new Label { Text = "REBUILD YOUR RIDE", Font = Fuentes.Regular(8), ForeColor = Colores.TextoSecundario, AutoSize = true, Left = 20, Top = 54 };
        sidebar.Controls.AddRange([brand, caption]);
        var home = new Button
        {
            Text = "Inicio", TextAlign = ContentAlignment.MiddleLeft,
            Left = 8, Top = 88, Width = 208, Height = 44, FlatStyle = FlatStyle.Flat,
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.Texto, Font = Fuentes.Regular(10),
            Padding = new Padding(38, 0, 0, 0)
        };
        home.FlatAppearance.BorderSize = 0;
        home.Click += (_, _) => Seleccionar("Inicio");
        sidebar.Controls.Add(home);
        var y = 140;
        foreach (var item in MenuPorPermisos.Obtener(permissions))
        {
            var button = new Button
            {
                Text = item.Texto, TextAlign = ContentAlignment.MiddleLeft,
                Left = 8, Top = y, Width = 208, Height = 44, FlatStyle = FlatStyle.Flat,
                BackColor = Colores.Superficie, ForeColor = Colores.Texto, Font = Fuentes.Regular(10),
                Padding = new Padding(38, 0, 0, 0)
            };
            button.FlatAppearance.BorderSize = 0;
            var glyph = new Label
            {
                Text = Iconos.FluentDisponible ? item.GlifoFluent : item.GlifoAlternativo,
                Left = 18, Top = y + 10, Width = 24, Height = 24, ForeColor = Colores.TextoSecundario,
                Font = Iconos.Fuente, BackColor = Color.Transparent, TextAlign = ContentAlignment.MiddleCenter
            };
            var texto = item.Texto;
            button.Click += (_, _) => Seleccionar(texto);
            glyph.Click += (_, _) => Seleccionar(texto);
            sidebar.Controls.Add(button);
            sidebar.Controls.Add(glyph);
            _navButtons.Add(button);
            y += 48;
        }

        var right = new Panel { Dock = DockStyle.Fill, BackColor = Colores.Fondo };
        var topbar = new Panel { Dock = DockStyle.Top, Height = 72, BackColor = Colores.Superficie, Padding = new Padding(24, 0, 24, 0) };
        var userLabel = new Label
        {
            Text = $"{user.Nombre} {user.Apellidos}  ·  {user.Rol.Replace('_', ' ')}",
            AutoSize = true, ForeColor = Colores.TextoSecundario, Dock = DockStyle.Right,
            TextAlign = ContentAlignment.MiddleCenter
        };
        var logout = new Button
        {
            Text = "Cerrar sesión", Dock = DockStyle.Right, Width = 125, FlatStyle = FlatStyle.Flat,
            ForeColor = Colores.Texto, BackColor = Colores.SuperficieElevada
        };
        logout.Click += async (_, _) => { try { await api.LogoutAsync(); } catch { /* ignore */ } Close(); };
        var bell = new Button
        {
            Text = Iconos.Campana, Dock = DockStyle.Right, Width = 52, FlatStyle = FlatStyle.Flat,
            ForeColor = Colores.Texto, BackColor = Colores.Superficie, Font = Iconos.Fuente
        };
        bell.Click += (_, _) => MessageBox.Show("Las notificaciones se conectarán en una tarea posterior.", "Notificaciones");
        topbar.Controls.Add(userLabel);
        topbar.Controls.Add(logout);
        topbar.Controls.Add(bell);

        var pageHeader = new Panel { Dock = DockStyle.Top, Height = 82, Padding = new Padding(32, 24, 32, 0), BackColor = Colores.Fondo };
        _sectionTitle.Left = 0;
        _sectionTitle.Top = 0;
        pageHeader.Controls.Add(_sectionTitle);
        _content.Controls.Add(new DashboardView(_api, permissions) { Dock = DockStyle.Fill });
        right.Controls.Add(_content);
        right.Controls.Add(pageHeader);
        right.Controls.Add(topbar);
        Controls.Add(right);
        Controls.Add(sidebar);
    }

    private void Seleccionar(string title)
    {
        _sectionTitle.Text = title;
        _content.Controls.Clear();
        if (title.Equals("Inicio", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new DashboardView(_api, _navPermissions) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Pedidos", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new PedidosControl(_api, _puedeEditarPedidos) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Calendario", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new CalendarioControl(_api, _puedeEditarCalendario) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Equipo", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new EquipoControl(_api, _puedeEditarEquipo) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Cuentas", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new CuentasControl(_api, _puedeEditarCuentas) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Almacén", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new AlmacenControl(_api, _puedeEditarAlmacen) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Informes", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new InformesControl(_api, _puedeEditarInformes) { Dock = DockStyle.Fill });
            return;
        }
        if (title.Equals("Configuración", StringComparison.OrdinalIgnoreCase))
        {
            _content.Controls.Add(new ConfiguracionControl(_api, _puedeEditarConfiguracion) { Dock = DockStyle.Fill });
            return;
        }
        _content.Controls.Add(new Label
        {
            Text = $"Sección: {title}. La funcionalidad se desarrollará en su tarea correspondiente.",
            AutoSize = true, ForeColor = Colores.TextoSecundario, Top = 20
        });
    }
}

import { useEffect, useState } from "react";
import {
  Activity,
  Bell,
  CalendarDays,
  ClipboardList,
  Command,
  FlaskConical,

  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Package,
  Pill,
  Receipt,
  Search,
  Stethoscope,
  Sun,
  UsersRound,
  X,
} from "lucide-react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { clearSession, getCurrentUser } from "../features/auth/session";
import { getNavigationForUser } from "../navigation/navigation";
import { useQueryClient } from "@tanstack/react-query";
import { apiClient } from "../api/client";
import { getRefreshToken } from "../features/auth/session";
import { getStoredTheme, setTheme, type Theme } from "../theme";

const iconMap: Record<string, typeof Activity> = {
  dashboard: LayoutDashboard,
  patients: UsersRound,
  appointments: CalendarDays,
  doctors: Stethoscope,
  "medical-records": ClipboardList,
  laboratory: FlaskConical,
  prescriptions: Pill,
  medicines: Package,
  inventory: Activity,
  invoices: Receipt,
  notifications: Bell,
};

export function AppShell() {
  const cache = useQueryClient();
  const navigate = useNavigate();
  const location = useLocation();
  const user = getCurrentUser();
  const navigation = getNavigationForUser(user);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [loggingOut, setLoggingOut] = useState(false);
  const [theme, setThemeState] = useState<Theme>(() => getStoredTheme());

  useEffect(() => {
    if (!paletteOpen && !mobileOpen) return;
    const previous = document.activeElement;
    const dialog = document.querySelector<HTMLElement>(paletteOpen ? ".command-palette" : ".mobile-nav");
    const items = () => Array.from(dialog?.querySelectorAll<HTMLElement>("input,button,a") ?? []);
    items()[0]?.focus();
    function contain(event: KeyboardEvent) {
      if (event.key !== "Tab") return;
      const nodes = items();
      const first = nodes[0], last = nodes[nodes.length - 1];
      if (document.activeElement === (event.shiftKey ? first : last)) {
        event.preventDefault();
        (event.shiftKey ? last : first)?.focus();
      }
    }
    document.addEventListener("keydown", contain);
    return () => {
      document.removeEventListener("keydown", contain);
      if (previous instanceof HTMLElement) previous.focus();
    };
  }, [mobileOpen, paletteOpen]);

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      const isCommand = event.metaKey || event.ctrlKey;
      if (isCommand && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setMobileOpen(false);
        setPaletteOpen((open) => !open);
      }
      if (event.key === "Escape") {
        setPaletteOpen(false);
        setMobileOpen(false);
      }
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, []);

  function toggleTheme() {
    const nextTheme: Theme =
      theme === "dark" ? "light" : "dark";

    document.documentElement.classList.add("theme-changing");

    setThemeState(nextTheme);
    setTheme(nextTheme);

    window.setTimeout(() => {
      document.documentElement.classList.remove("theme-changing");
    }, 360);
  }
  function openPalette() {
    setQuery("");
    setPaletteOpen(true);
  }

  function go(path: string) {
    setPaletteOpen(false);
    setMobileOpen(false);
    setQuery("");
    navigate(path);
  }

  async function handleLogout() {
    if (loggingOut) return;
    setLoggingOut(true);
    try {
      await apiClient.post("/auth/logout", { refreshToken: getRefreshToken() }, { timeout: 5000 });
    } catch {
      window.alert("Server sign-out failed. This browser session will be cleared.");
    } finally {
      cache.clear();
      clearSession();
      navigate("/login", { replace: true });
    }
  }

  const normalizedQuery = query.trim().toLowerCase();
  const filteredNavigation = normalizedQuery
    ? navigation.filter((item) => item.label.toLowerCase().includes(normalizedQuery))
    : navigation;

  const currentItem = navigation.find((item) =>
    item.path === "/"
      ? location.pathname === "/"
      : location.pathname === item.path || location.pathname.startsWith(`${item.path}/`),
  );

  return (
    <>
      <div className="app-shell">
        <header className="app-command-bar">
          <button className="app-command-brand" onClick={() => go("/")}>
            <img src="/favicon.svg" width="36" alt="" />
            <div><strong>Coursoin</strong><span>Hospital</span></div>
          </button>

          <button className="global-search" type="button" onClick={openPalette}>
            <Search size={17} />
            <span>Find a workspace</span>
            <kbd>Ctrl K</kbd>
          </button>

          <div className="command-actions">
            <button className="icon-button" type="button" aria-label="Search" onClick={openPalette}>
              <Command size={18} />
            </button>
            <button
              className="icon-button theme-toggle"
              type="button"
              aria-label={
                theme === "dark"
                  ? "Switch to light mode"
                  : "Switch to dark mode"
              }
              title={
                theme === "dark"
                  ? "Switch to light mode"
                  : "Switch to dark mode"
              }
              onClick={toggleTheme}
            >
              {theme === "dark" ? (
                <Sun size={18} />
              ) : (
                <Moon size={18} />
              )}
            </button>
            <button className="icon-button" type="button" aria-label="Notifications" onClick={() => go("/notifications")}>
              <Bell size={18} />

            </button>
            <div className="user-chip">
              <span className="avatar avatar-small">{(user?.displayName ?? user?.username ?? "U").slice(0, 1).toUpperCase()}</span>
              <span className="user-chip-name">{user?.displayName ?? user?.username ?? "User"}</span>
            </div>
            <button className="icon-button mobile-menu-button" type="button" aria-label="Open navigation" onClick={() => setMobileOpen(true)}>
              <Menu size={19} />
            </button>
          </div>
        </header>

        <div className="app-shell-body">
          <aside className="app-rail" aria-label="Primary navigation">
            <div className="rail-section-label">Workspace</div>
            <nav className="app-nav">
              {navigation.map((item) => {
                const Icon = iconMap[item.id] ?? Activity;
                return (
                  <NavLink
                    key={item.id}
                    to={item.path}
                    end={item.path === "/"}
                    className={({ isActive }) => `rail-link${isActive ? " active" : ""}`}
                    title={item.label}
                  >
                    <Icon size={18} />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </nav>
            <div className="rail-footer">
              <button className="rail-link rail-button" type="button" onClick={handleLogout}>
                <LogOut size={18} />
                <span>Sign out</span>
              </button>
            </div>
          </aside>

          <main className="app-main">
            <div className="workspace-context">
              <div>
                <span className="context-kicker">Active workspace</span>
                <strong>{currentItem?.label ?? "Coursoin"}</strong>
              </div>
              <div className="context-meta">

                <span>{user?.roles?.[0] ?? "USER"}</span>
              </div>
            </div>
            <div className="app-content">
              <Outlet />
            </div>
          </main>
        </div>

        {paletteOpen && (
          <div className="command-overlay" role="presentation" onMouseDown={() => setPaletteOpen(false)}>
            <section className="command-palette" role="dialog" aria-modal="true" aria-label="Command palette" onMouseDown={(event) => event.stopPropagation()}>
              <div className="command-palette-head">
                <Search size={18} />
                <input aria-label="Find a workspace" onKeyDown={e => { if (e.key === "Enter" && filteredNavigation[0]) go(filteredNavigation[0].path); }} value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Jump to a workspace..." />
                <button className="icon-button" type="button" onClick={() => setPaletteOpen(false)} aria-label="Close">
                  <X size={17} />
                </button>
              </div>
              <div className="command-palette-list">
                {filteredNavigation.map((item) => {
                  const Icon = iconMap[item.id] ?? Activity;
                  return (
                    <button key={item.id} type="button" className="command-item" onClick={() => go(item.path)}>
                      <span className="command-item-icon"><Icon size={17} /></span>
                      <span><strong>{item.label}</strong><small>{item.path === "/" ? "Command center" : "Open workspace"}</small></span>
                      <span className="command-arrow">↵</span>
                    </button>
                  );
                })}
                {filteredNavigation.length === 0 && <div className="command-empty">No workspace matches “{query}”.</div>}
              </div>
              <div className="command-palette-footer">
                <span><kbd>Tab</kbd> navigate</span>
                <span><kbd>Enter</kbd> open</span>
                <span><kbd>Esc</kbd> close</span>
              </div>
            </section>
          </div>
        )}

        {mobileOpen && (
          <div className="mobile-nav-overlay" onMouseDown={() => setMobileOpen(false)}>
            <aside role="dialog" aria-label="Navigation" aria-modal="true" className="mobile-nav" onMouseDown={(event) => event.stopPropagation()}>
              <div className="mobile-nav-head">
                <div className="app-command-brand">
                  <img src="/favicon.svg" width="32" alt="" />
                  <div><strong>Coursoin</strong><span>Hospital</span></div>
                </div>
                <button className="icon-button" type="button" aria-label="Close navigation" onClick={() => setMobileOpen(false)}><X size={18} /></button>
              </div>
              <nav className="mobile-nav-list">
                {navigation.map((item) => {
                  const Icon = iconMap[item.id] ?? Activity;
                  return <NavLink key={item.id} to={item.path} onClick={() => setMobileOpen(false)} className="mobile-nav-link"><Icon size={18} /><span>{item.label}</span></NavLink>;
                })}
              </nav>
              <button className="mobile-signout" type="button" onClick={handleLogout}><LogOut size={17} /> Sign out</button>
            </aside>
          </div>
        )}
      </div>

    </>
  );
}

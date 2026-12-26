import { Navigate, Outlet, useLocation } from "react-router-dom";
import { getAccessToken, getCurrentUser } from "../features/auth/session";
import { getNavigationForUser } from "../navigation/navigation";

export function ProtectedRoute() {
  const { pathname } = useLocation();
  const user = getCurrentUser();
  if (!getAccessToken() || !user) return <Navigate to="/login" replace />;
  const section = "/" + pathname.split("/")[1];
  const paths = getNavigationForUser(user).map(item => item.path);
  const clinical = ["/medical-records", "/laboratory"].includes(section);
  if (!paths.includes(clinical ? "/patients" : section)) {
    return <Navigate to={paths[0] ?? "/login"} replace />;
  }
  return <Outlet />;
}

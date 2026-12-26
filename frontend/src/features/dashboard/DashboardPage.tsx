import { CalendarDays, ChevronRight, FlaskConical, Users, Activity } from "lucide-react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { getCurrentUser } from "../auth/session";
import { getNavigationForUser } from "../../navigation/navigation";
import { getDashboardSummary } from "./api";

export function DashboardPage() {
  const user = getCurrentUser();
  const { data, isError, isPending, refetch } = useQuery({
    queryKey: ["dashboard", "summary", user?.id],
    queryFn: getDashboardSummary,
    refetchInterval: 60000,
    retry: 1,
  });
  const actions = [
    ["Register patient", "/patients/new"],
    ["Schedule appointment", "/appointments/new"],
    ["Find a doctor", "/doctors"],
    ["Review stock", "/inventory"],
    ["Review invoices", "/invoices"],
  ].filter(([, path]) => getNavigationForUser(user).some(item => path.startsWith(item.path + "/") || item.path === path));
  const metrics = [
    { label: "Active patients", value: data?.activePatients, Icon: Users },
    { label: "Appointments today", value: data?.todayAppointments, Icon: CalendarDays },
    { label: "Pending lab requests", value: data?.pendingLaboratoryWork, Icon: FlaskConical },
    { label: "API health", value: data?.systemStatus, Icon: Activity },
  ];
  return <section className="operations">
    <h1>Welcome, {(user?.displayName || user?.username)?.split(" ")[0]}</h1>
    {isError ? <div role="alert">Summary unavailable. <button className="app-button" onClick={() => void refetch()}>Retry</button></div>
      : isPending ? <p role="status">Loading summary…</p>
      : <dl>{metrics.map(({ label, value, Icon }) =>
        <div key={label}><dt><Icon aria-hidden size={23}/>{label}</dt><dd>{value}</dd></div>)}</dl>}
    <div className="desk">
      <section><h2>Today’s workflow</h2>
        <Link to="/appointments"><CalendarDays/>Appointment schedule<ChevronRight/></Link>
        <Link to="/patients"><Users/>Patient records and lab results<ChevronRight/></Link>
        <Link to="/notifications"><Activity/>Notifications<ChevronRight/></Link>
      </section>
      <section><h2>Quick actions</h2>
        {actions.map(([name,path]) => <Link key={path} to={path}>{name}<ChevronRight/></Link>)}
      </section>
    </div>
  </section>;
}

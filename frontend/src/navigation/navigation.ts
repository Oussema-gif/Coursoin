import type { UserSummary } from "../features/auth/types";

export type NavigationItem = {
  id: string;
  label: string;
  path: string;
  roles: string[];
};

export const navigationItems: NavigationItem[] = [
  {
    id: "dashboard",
    label: "Dashboard",
    path: "/",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST"],
  },
  {
    id: "patients",
    label: "Patients",
    path: "/patients",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST"],
  },
  {
    id: "appointments",
    label: "Appointments",
    path: "/appointments",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST"],
  },
  {
    id: "doctors",
    label: "Doctors",
    path: "/doctors",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST"],
  },
  {
    id: "medicines",
    label: "Medicines",
    path: "/medicines",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST"],
  },
  {
    id: "inventory",
    label: "Inventory",
    path: "/inventory",
    roles: ["ADMINISTRATOR", "RECEPTIONIST"],
  },
  {
    id: "invoices",
    label: "Invoices",
    path: "/invoices",
    roles: ["ADMINISTRATOR", "RECEPTIONIST"],
  },
  {
    id: "notifications",
    label: "Notifications",
    path: "/notifications",
    roles: ["ADMINISTRATOR", "DOCTOR", "RECEPTIONIST", "PATIENT"],
  },
];

export function getNavigationForUser(
  user: UserSummary | null,
): NavigationItem[] {
  if (!user) return [];

  return navigationItems.filter((item) =>
    item.roles.some((role) => user.roles.includes(role)),
  );
}

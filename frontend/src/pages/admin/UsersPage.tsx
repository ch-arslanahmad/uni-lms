import FilterDropdown from "../../components/FilterDropdown";
import FilterSelect from "../../components/FilterSelect";
import { SearchInput } from "../../components/SearchInput";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { Button } from "../../components/ui/button";
import { Pencil, Plus, Upload } from "lucide-react";
import { useMemo, useState } from "react";
import { NavLink, Link } from "react-router-dom";
import { type User } from "../../models";
import {
  type TableFilter,
  UserColumns,
  UserFilters,
  UserSearchKeys,
} from "../../components/userTableConfig";
import { saveUser, useAdminStore } from "../../lib/adminStore";
import { useEffect } from "react";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "../../components/ui/dialog";
import { Input } from "../../components/ui/input";
import { Label } from "../../components/ui/label";

export { type TableFilter, UserColumns, UserFilters, UserSearchKeys };

type UserDialogProps = {
  dialog: { kind: "user"; row?: User } | null;
  dialogValues: Record<string, string>;
  setDialogValues: (next: Record<string, string> | ((prev: Record<string, string>) => Record<string, string>)) => void;
  dialogError: string | null;
  dialogPending: boolean;
  deptOptions: { value: string; label: string }[];
  onSubmit: () => Promise<void>;
  onClose: (open: boolean) => void;
};

function UserDialog({
  dialog,
  dialogValues,
  setDialogValues,
  dialogError,
  dialogPending,
  deptOptions,
  onSubmit,
  onClose,
}: UserDialogProps) {
  if (!dialog) return null;

  const roleOptions = [
    { value: "student", label: "Student" },
    { value: "teacher", label: "Teacher" },
    { value: "admin", label: "Admin" },
  ];

  const fields: { name: string; label: string; type?: "text" | "select"; options?: { value: string; label: string }[]; placeholder?: string; required?: boolean }[] = [
    { name: "name", label: "Name", placeholder: "Full name", required: true },
    { name: "email", label: "Email", placeholder: "name@example.edu", required: true },
    { name: "role", label: "Role", type: "select", options: roleOptions },
    { name: "department", label: "Department", type: "select", options: deptOptions },
  ];

  return (
    <Dialog open={!!dialog} onOpenChange={onClose}>
      <DialogContent className="sm:max-w-[440px]" showCloseButton={!dialogPending}>
        <DialogHeader>
          <DialogTitle>{dialog.row ? "Edit User" : "New User"}</DialogTitle>
          <DialogDescription>
            {dialog.row ? "Change the user's account details and save." : "Create a new user account on the server."}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4 py-2 text-sm">
          {fields.map((field) => (
            <div key={field.name} className="grid grid-cols-[100px_1fr] items-center gap-3">
              <Label htmlFor={`user-edit-${field.name}`} className="text-right text-xs font-medium">{field.label}</Label>
              {field.type === "select" ? (
                <select id={`user-edit-${field.name}`} value={dialogValues[field.name] ?? ""} disabled={dialogPending} onChange={(event) => setDialogValues((current: Record<string, string>) => ({ ...current, [field.name]: event.target.value }))} className="flex h-8 w-full rounded-md border border-input bg-background px-2.5 py-1 text-xs shadow-xs disabled:opacity-60">
                  {field.options?.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                </select>
              ) : (
                <Input id={`user-edit-${field.name}`} type="text" value={dialogValues[field.name] ?? ""} disabled={dialogPending} placeholder={field.placeholder} onChange={(event) => setDialogValues((current: Record<string, string>) => ({ ...current, [field.name]: event.target.value }))} className="h-8 text-xs" />
              )}
            </div>
          ))}
          <div className="grid grid-cols-[100px_1fr] items-center gap-3">
            <Label htmlFor="user-edit-disabled" className="text-right text-xs font-medium">Disabled</Label>
            <div className="flex items-center gap-2">
              <input id="user-edit-disabled" type="checkbox" checked={dialogValues.disabled === "true"} onChange={(event) => setDialogValues((current: Record<string, string>) => ({ ...current, disabled: String(event.target.checked) }))} disabled={dialogPending} className="h-4 w-4 rounded border-input border bg-background text-xs shadow-sm focus:ring-primary" />
              <Label htmlFor="user-edit-disabled" className="text-xs text-muted-foreground cursor-pointer">Disabled account</Label>
            </div>
          </div>
        </div>
        {dialogError && <div role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-2.5 text-xs text-destructive">{dialogError}</div>}
        <DialogFooter className="gap-2 sm:gap-0">
          <Button type="button" variant="outline" size="sm" disabled={dialogPending} onClick={() => onClose(false)}>Cancel</Button>
          <Button type="button" size="sm" disabled={dialogPending} onClick={() => onSubmit()}>{dialogPending ? "Saving…" : dialog.row ? "Save Changes" : "Create"}</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

// A single filter control. Its options are read from the data,
// so they can never go stale or be listed twice.
function FilterControl<T extends object>({
  filter,
  data,
  value,
  onChange,
}: {
  filter: TableFilter<T>;
  data: T[];
  value: string;
  onChange: (next: string) => void;
}) {
  const options = [
    "all",
    ...[...new Set(data.map((row) => String(row[filter.field] ?? "")))]
      .filter(Boolean)
      .sort(),
  ];
  return (
    <div className="flex items-center gap-2">
      <span className="text-sm capitalize text-muted-foreground">
        {filter.field}
      </span>
      {filter.variant === "dropdown" ? (
        <FilterDropdown filters={options} value={value} onChange={onChange} />
      ) : (
        <FilterSelect filters={options} value={value} onChange={onChange} />
      )}
    </div>
  );
}

// Shared table page: Users, Students and Teachers differ only in
// data, columns, search fields and filters.
function UsersPage<T extends object>({
  title,
  data,
  columns,
  searchKeys,
  filters,
}: {
  title: string;
  data: T[];
  columns: Column<T>[];
  searchKeys: (keyof T & string)[];
  filters: TableFilter<T>[];
}) {
  const store = useAdminStore();
const { apiError } = useAdminStore();
  const [search, setSearch] = useState("");


  // One selected value per filter field; absent means "all".
  // a record used to store field value (department) and stored value in it (CS, EE, etc.) for filtering the table data.
  const [selected, setSelected] = useState<Record<string, string>>({});
  const [dialog, setDialog] = useState<{ kind: "user"; row?: User } | null>(null);
  const [dialogValues, setDialogValues] = useState<Record<string, string>>({});
  const [dialogError, setDialogError] = useState<string | null>(null);
  const [dialogPending, setDialogPending] = useState(false);

  // Every filter must pass (AND), then the query must match one of the search keys.
  const rows = useMemo(() => {
    const query = search.trim().toLowerCase();
    return data.filter(
      (row) =>
        filters.every((filter) => {
          const value = selected[filter.field] ?? "all"; // "all is default" means no filter for this field.
          return value === "all" || String(row[filter.field]) === value;
        }) &&
        // true if any of the keys match the search query.
        searchKeys.some((key) =>
          String(row[key] ?? "")
            .toLowerCase()
            .includes(query),
        ),
    );
  }, [data, filters, searchKeys, search, selected]);

  const tableColumns = useMemo<Column<T>[]>(() => [
    ...columns,
    {
      key: "disabled" as keyof T & string,
      label: "Status",
      render: (row) => {
        const user = row as T & { disabled?: boolean };
        return user.disabled ? (
          <span className="text-xs px-2 py-0.5 rounded-full bg-muted text-muted-foreground">
            Disabled
          </span>
        ) : (
          <span className="text-xs px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-700 dark:text-emerald-400 border border-emerald-500/20">
            Enabled
          </span>
        );
      },
    },
    {
      key: "id" as keyof T & string,
      id: "account-action",
      label: "",
      sortable: false,
      render: (row) => {
        const user = row as T & { id: number; disabled?: boolean; name?: string; email?: string; role?: string; department?: string };
        return (
          <div className="flex items-center gap-1">
            <Button
              type="button"
              variant="ghost"
              size="sm"
              aria-label={`Edit user ${user.id}`}
              onClick={(e) => {
                e.stopPropagation();
                setDialog({ kind: "user", row: user as unknown as User });
              }}
            >
              <Pencil size={14} />
            </Button>
          </div>
        );
      },
    },
  ], [columns]);

  const closeDialog = (open: boolean) => {
    if (!open && !dialogPending) {
      setDialog(null);
      setDialogError(null);
    }
  };

  useEffect(() => {
    if (!dialog) return;
    setDialogValues({
      name: dialog.row?.name ?? "",
      email: dialog.row?.email ?? "",
      role: dialog.row?.role ?? "student",
      department: dialog.row?.department ?? "",
      disabled: String(dialog.row?.disabled ?? false),
    });
    setDialogError(null);
  }, [dialog]);

  const submitDialog = async () => {
    if (!dialog || dialogPending) return;
    const missing = ["name", "email"].filter((field) => !dialogValues[field]?.trim());
    if (missing.length) {
      setDialogError(`Required: ${missing.join(", ")}.`);
      return;
    }
    setDialogPending(true);
    setDialogError(null);
    try {
      const error = await saveUser(dialog.row?.id ?? 0, {
        name: dialogValues.name,
        email: dialogValues.email,
        role: dialogValues.role ?? "student",
        department: dialogValues.department,
        disabled: dialogValues.disabled === "true",
      });
      if (error) setDialogError(error);
      else setDialog(null);
    } finally {
      setDialogPending(false);
    }
  };

  const deptOptions = useMemo(
    () =>
      store?.departments.map((d) => ({ value: d.code, label: `${d.code} — ${d.name}` })) ?? [],
    [store?.departments],
  );

  return (
    <div className="flex flex-col min-h-screen p-4">
      {apiError && <div role="alert" className="mb-3 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{apiError}</div>}
      <div className="flex items-center justify-between pb-2 mb-4 border-b">
        <div className="flex items-center gap-4">
          <h1 className="text-2xl font-bold">{title}</h1>
          <Link to="/admin/users/new">
            <Button variant="outline" size="sm" className="gap-2">
              <Plus size={14} /> New User
            </Button>
          </Link>
        </div>
        <div className="flex gap-2">
          <NavLink
            to="/admin/users"
            className={({ isActive }) =>
              `px-3 py-1.5 rounded-md text-sm font-medium transition-colors ${
                isActive
                  ? "bg-primary text-primary-foreground"
                  : "text-muted-foreground hover:bg-muted"
              }`
            }
          >
            All Users
          </NavLink>
          <NavLink
            to="/admin/students"
            className={({ isActive }) =>
              `px-3 py-1.5 rounded-md text-sm font-medium transition-colors ${
                isActive
                  ? "bg-primary text-primary-foreground"
                  : "text-muted-foreground hover:bg-muted"
              }`
            }
          >
            Students
          </NavLink>
          <NavLink
            to="/admin/teachers"
            className={({ isActive }) =>
              `px-3 py-1.5 rounded-md text-sm font-medium transition-colors ${
                isActive
                  ? "bg-primary text-primary-foreground"
                  : "text-muted-foreground hover:bg-muted"
              }`
            }
          >
            Teachers
          </NavLink>
        </div>
      </div>
      <div className="flex flex-wrap items-center align-middle gap-4 py-4">
        <SearchInput value={search} onChange={setSearch} />
        {filters.map((filter) => (
          <FilterControl
            key={filter.field}
            filter={filter}
            data={data}
            value={selected[filter.field] ?? "all"}
            onChange={(next) =>
              setSelected((prev) => ({ ...prev, [filter.field]: next }))
            }
          />
        ))}
        <Link to="/admin/data-transfer" className="ml-auto">
          <Button variant="outline" size="sm" className="gap-2">
            <Upload size={15} /> Import / Export CSV
          </Button>
        </Link>
      </div>
      <UserDialog
        dialog={dialog}
        dialogValues={dialogValues}
        setDialogValues={setDialogValues}
        dialogError={dialogError}
        dialogPending={dialogPending}
        deptOptions={deptOptions}
        onSubmit={submitDialog}
        onClose={closeDialog}
      />
      <SimpleTable columns={tableColumns} data={rows} paginated={true} />
    </div>
  );
}

export default UsersPage;

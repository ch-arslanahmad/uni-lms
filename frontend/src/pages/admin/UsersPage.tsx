import FilterDropdown from "../../components/FilterDropdown";
import FilterSelect from "../../components/FilterSelect";
import { SearchInput } from "../../components/SearchInput";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { Button } from "../../components/ui/button";
import { Trash2, Upload } from "lucide-react";
import { useMemo, useState } from "react";
import { NavLink, Link } from "react-router-dom";
import {
  type TableFilter,
  UserColumns,
  UserFilters,
  UserSearchKeys,
} from "../../components/userTableConfig";
import { deleteUser, useAdminStore } from "../../lib/adminStore";

export { type TableFilter, UserColumns, UserFilters, UserSearchKeys };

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
  const { apiError } = useAdminStore();
  const [search, setSearch] = useState("");
  const [pendingUserId, setPendingUserId] = useState<number | null>(null);

  // One selected value per filter field; absent means "all".
  // a record used to store field value (department) and stored value in it (CS, EE, etc.) for filtering the table data.
  const [selected, setSelected] = useState<Record<string, string>>({});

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
      key: "id" as keyof T & string,
      id: "account-action",
      label: "",
      sortable: false,
      render: (row) => {
        const user = row as T & { id: number; disabled?: boolean };
        return user.disabled ? (
          <span className="text-xs text-muted-foreground">Disabled</span>
        ) : (
          <Button
            type="button"
            variant="ghost"
            size="sm"
            aria-label={`Delete user ${user.id}`}
            disabled={pendingUserId === user.id}
            onClick={async (event) => {
              event.stopPropagation();
              if (!window.confirm("Permanently delete this user account? Related records may prevent deletion.")) return;
              setPendingUserId(user.id);
              await deleteUser(user.id);
              setPendingUserId(null);
            }}
            className="text-destructive hover:text-destructive"
          >
            <Trash2 size={15} />
          </Button>
        );
      },
    },
  ], [columns, pendingUserId]);

  return (
    <div className="flex flex-col min-h-screen p-4">
      {apiError && <div role="alert" className="mb-3 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{apiError}</div>}
      <div className="flex items-center justify-between pb-2 mb-4 border-b">
        <h1 className="text-2xl font-bold">{title}</h1>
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
      <SimpleTable columns={tableColumns} data={rows} paginated={true} />
    </div>
  );
}

export default UsersPage;

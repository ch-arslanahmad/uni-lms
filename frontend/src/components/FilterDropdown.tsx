import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "./ui/select";

function formatOption(option: string | null | undefined) {
  const safeOption = typeof option === "string" ? option : "";
  return safeOption === "all"
    ? "All"
    : safeOption
      ? safeOption.charAt(0).toUpperCase() + safeOption.slice(1)
      : "All";
}

function FilterDropdown({
  filters,
  value,
  onChange,
}: {
  filters: string[];
  value: string;
  onChange: (value: string) => void;
}) {
  const safeFilters = filters.filter(
    (option): option is string => typeof option === "string" && option.trim().length > 0,
  );

  return (
    <Select
      value={value}
      onValueChange={(next) => {
        if (next != null) onChange(String(next));
      }}
    >
      <SelectTrigger size="sm" className="min-w-28">
        <SelectValue>
          {(current) => formatOption(String(current ?? "all"))}
        </SelectValue>
      </SelectTrigger>
      <SelectContent>
        {safeFilters.map((option) => (
          <SelectItem key={option} value={option}>
            {formatOption(option)}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}

export default FilterDropdown;

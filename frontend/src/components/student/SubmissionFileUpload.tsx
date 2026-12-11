import { useState } from "react";
import { Upload } from "lucide-react";
import { Input } from "../ui/input";
import { Label } from "../ui/label";

const MAX_FILE_BYTES = 2 * 1024 * 1024;
const ALLOWED_EXTENSIONS = new Set(["pdf", "docx", "csv", "md", "markdown", "txt"]);

type SubmissionFileUploadProps = {
  id: string;
  fileName: string;
  onFileChange: (fileName: string) => void;
  onFileSelected?: (file: File | null) => void;
  accept?: string;
  label?: string;
  hint?: string;
  disabled?: boolean;
  onValidationError?: (message: string | null) => void;
};

export function SubmissionFileUpload({
  id,
  fileName,
  onFileChange,
  onFileSelected,
  accept,
  label = "Upload file",
  hint,
  disabled,
  onValidationError,
}: SubmissionFileUploadProps) {
  const [validationError, setValidationError] = useState<string | null>(null);

  function reportError(message: string | null) {
    setValidationError(message);
    onValidationError?.(message);
  }

  return (
    <div className="space-y-2">
      <Label htmlFor={id}>{label}</Label>
      <label
        htmlFor={id}
        className={`flex flex-col items-center justify-center gap-2 rounded-lg border border-dashed px-4 py-6 text-center text-sm ${disabled ? "cursor-not-allowed opacity-60" : "cursor-pointer hover:bg-muted/50"}`}
      >
        <Upload className="size-5 text-muted-foreground" />
        <span className="font-medium">{fileName || "Click to choose a file"}</span>
        <span className="text-xs text-muted-foreground">
          {fileName ? "Click to replace" : hint || "PDF, DOCX, CSV, Markdown, or plain text · up to 2 MiB"}
        </span>
      </label>
      <Input
        id={id}
        type="file"
        className="hidden"
        accept={accept ?? ".pdf,.docx,.csv,.md,.markdown,.txt,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,text/csv,text/markdown,text/plain"}
        disabled={disabled}
        onChange={(e) => {
          const file = e.target.files?.[0] ?? null;
          if (file) {
            const extension = file.name.split(".").pop()?.toLowerCase() ?? "";
            if (!ALLOWED_EXTENSIONS.has(extension)) {
              reportError("Choose a PDF, DOCX, CSV, Markdown, or plain text file.");
              e.currentTarget.value = "";
              onFileChange("");
              onFileSelected?.(null);
              return;
            }
            if (file.size > MAX_FILE_BYTES) {
              reportError("The maximum file size is 2 MiB.");
              e.currentTarget.value = "";
              onFileChange("");
              onFileSelected?.(null);
              return;
            }
          }
          reportError(null);
          onFileChange(file?.name ?? fileName);
          onFileSelected?.(file);
        }}
      />
      {validationError && <p role="alert" className="text-sm text-destructive">{validationError}</p>}
    </div>
  );
}

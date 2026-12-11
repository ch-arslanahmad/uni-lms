export type CsvDataType = "users" | "enrollments" | "subjects";

export interface DataOption {
  id: CsvDataType;
  title: string;
  description: string;
  columns: string[];
  sampleFilename: string;
}

export const csvDataOptions: DataOption[] = [
  {
    id: "users",
    title: "Users (Accounts)",
    description: "Students, Teachers, and Staff accounts with roles and departments.",
    columns: ["name", "email", "role (student|teacher|admin)", "department_code"],
    sampleFilename: "users_template.csv",
  },
  {
    id: "enrollments",
    title: "Student Section Enrollments",
    description: "Batch enroll students into class sections for an academic term.",
    columns: ["student_roll_no", "term_name", "class_section_code"],
    sampleFilename: "enrollments_template.csv",
  },
  {
    id: "subjects",
    title: "Course Catalog & Subjects",
    description: "Master list of subjects, credit hours, and offering departments.",
    columns: ["subject_code", "title", "department_code", "credit_hours"],
    sampleFilename: "subjects_template.csv",
  },
];

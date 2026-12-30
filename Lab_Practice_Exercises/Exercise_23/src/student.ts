/**
 * Exercise 23 (Part 2): Student Class, Inheritance, Interfaces, and Array of Student Objects.
 */
interface Identifiable {
  readonly id: number;
  describe(): string;
}

class Student implements Identifiable {
  constructor(
    readonly id: number,
    public name: string,
    public department: string,
    public marks: number
  ) {
    if (!Number.isInteger(id) || id <= 0 || !Number.isFinite(marks) || marks < 0 || marks > 100) {
      throw new Error("Invalid student details");
    }
  }

  describe(): string {
    return `${this.id} | ${this.name} | ${this.department} | ${this.marks}`;
  }

  isPass(): boolean {
    return this.marks >= 35;
  }
}

class GraduateStudent extends Student {
  constructor(
    id: number,
    name: string,
    department: string,
    marks: number,
    public thesisTitle: string
  ) {
    super(id, name, department, marks);
  }

  override describe(): string {
    return `${super.describe()} | Thesis: ${this.thesisTitle}`;
  }
}

const students: Student[] = [
  new Student(101, "Ananya", "CSE", 91),
  new Student(102, "Ravi", "ECE", 32),
  new GraduateStudent(103, "Meera", "IT", 96, "Cloud Microservices")
];

console.log("--- Student Directory ---");
for (const student of students) {
  console.log(`${student.describe()} -> ${student.isPass() ? "PASS" : "FAIL"}`);
}

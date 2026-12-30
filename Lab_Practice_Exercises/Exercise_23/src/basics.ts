/**
 * Exercise 23 (Part 1): TypeScript Variables, Data Types, Arrays, Functions, Loops, and Conditions.
 */
const programName: string = "Wipro TalentNext Phase 2";
const batchYear: number = 2026;
const isActive: boolean = true;
const marksList: number[] = [91, 84, 95, 76, 32];

function calculateAverage(scores: number[]): number {
  let total = 0;
  for (const score of scores) {
    total += score;
  }
  return Number((total / scores.length).toFixed(2));
}

function classifyGrade(marks: number): string {
  if (marks >= 90) return "A+";
  if (marks >= 75) return "A";
  if (marks >= 50) return "B";
  if (marks >= 35) return "C";
  return "FAIL";
}

console.log(`Program: ${programName} (${batchYear}) | Active: ${isActive}`);
console.log(`Average Marks: ${calculateAverage(marksList)}`);

for (let i = 0; i < marksList.length; i++) {
  console.log(`Score #${i + 1}: ${marksList[i]} -> Grade ${classifyGrade(marksList[i])}`);
}

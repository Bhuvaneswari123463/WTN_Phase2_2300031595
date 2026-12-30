const rules = [
  { label: '8–72 characters', test: (v: string) => v.length >= 8 && v.length <= 72 },
  { label: 'One uppercase letter', test: (v: string) => /[A-Z]/.test(v) },
  { label: 'One lowercase letter', test: (v: string) => /[a-z]/.test(v) },
  { label: 'One number', test: (v: string) => /\d/.test(v) },
  { label: 'One special character', test: (v: string) => /[^A-Za-z\d]/.test(v) },
];

export function PasswordChecklist({ password }: { password: string }) {
  return (
    <ul className="mt-2 grid grid-cols-1 gap-1 text-xs sm:grid-cols-2">
      {rules.map((rule) => {
        const passed = rule.test(password);
        return (
          <li
            key={rule.label}
            className={`flex items-center gap-1.5 ${passed ? 'text-teal-700' : 'text-slate-500'}`}
          >
            <span
              className={`inline-block h-1.5 w-1.5 rounded-full ${passed ? 'bg-teal-600' : 'bg-slate-300'}`}
            />
            {rule.label}
          </li>
        );
      })}
    </ul>
  );
}

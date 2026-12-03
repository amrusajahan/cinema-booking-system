export default function ComingSoon({ title, step }) {
    return (
        <section>
            <h1 className="mb-2 text-3xl font-bold">{title}</h1>
            <p className="rounded-2xl border border-dashed border-slate-700 p-8 text-center text-slate-400">
                This section is built in Step {step}.
            </p>
        </section>
    );
}
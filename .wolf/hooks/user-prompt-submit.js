import { takeTaskReview } from "./task-review.js";
import { hookReceipt } from './visibility.js';
import { activeContext } from "./handoff-state.js";
import { updateNotice } from "./runtime-updates.js";
import { detectAgent, getProjectDir, ensureWolfDir, readJSON, recordInjection, readStdin, hookMain, getSessionFilePath } from "./shared.js";
import { mutateJSON, HOOK_LOCK_BUDGET_MS } from "./anatomy-lock.js";
async function main() {
    ensureWolfDir();
    let input = {};
    try {
        input = JSON.parse(await readStdin());
    }
    catch { }
    const sessionFile = getSessionFilePath(input);
    // Drain-and-clear: read and clear must be one transaction or a concurrent
    // writer's reminder is dropped without ever being shown (#83).
    let drained = [];
    mutateJSON(sessionFile, {}, HOOK_LOCK_BUDGET_MS, (session) => {
        drained = session.pending_reminders ?? [];
        if (drained.length === 0)
            return;
        session.pending_reminders = [];
        recordInjection(session, "reminders", drained.join("\n\n"));
    });
    const active = activeContext(getProjectDir(), detectAgent(), input.session_id ?? "");
    if (active)
        drained.push(active);
    const review = takeTaskReview(getProjectDir(), detectAgent(), input.session_id ?? "");
    if (review)
        drained.push(review);
    const notice = (detectAgent() === "claude" || detectAgent() === "codex" ? updateNotice(getProjectDir(), input.session_id ?? "") : undefined) ?? hookReceipt(getProjectDir(), detectAgent(), { ...input, prompt_id: String(readJSON(sessionFile, {}).stop_count ?? 0) });
    if (!drained.length && !notice)
        return;
    process.stdout.write(JSON.stringify({ ...(notice ? { systemMessage: notice } : {}), ...(drained.length ? { hookSpecificOutput: { hookEventName: "UserPromptSubmit", additionalContext: drained.join("\n\n") } } : {}) }));
}
hookMain("user-prompt-submit", main);
//# sourceMappingURL=user-prompt-submit.js.map
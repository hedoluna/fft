import assert from 'node:assert/strict';
import { execFileSync, spawnSync } from 'node:child_process';
import { copyFileSync, mkdirSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { basename, dirname, join, relative, resolve } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

const repo = fileURLToPath(new URL('../../', import.meta.url));
const projectPlaceholder = '${CLAUDE_PROJECT_DIR}';
const settings = JSON.parse(readFileSync(join(repo, '.claude/settings.json'), 'utf8'));
const tracked = new Set(execFileSync('git', [
    'ls-files', '-z', '--', '.wolf/hooks', '.wolf/config.json', '.wolf/OPENWOLF.md',
], { cwd: repo, encoding: 'utf8' }).split('\0').filter(Boolean));

test('OpenWolf commands work with only the files supplied by Git', async (t) => {
    const root = mkdtempSync(join(tmpdir(), 'fft checkout with spaces '));
    t.after(() => rmSync(root, { recursive: true, force: true }));
    for (const file of tracked) {
        const destination = join(root, file);
        mkdirSync(dirname(destination), { recursive: true });
        copyFileSync(join(repo, file), destination);
    }

    const cwd = join(root, 'nested directory');
    mkdirSync(cwd);
    const env = {
        ...process.env,
        CLAUDE_PROJECT_DIR: root,
        CLAUDECODE: '1',
        OPENWOLF_NO_UPDATE: '1',
    };

    function run(script, args, input) {
        assert.ok(script.startsWith(projectPlaceholder + '/.wolf/hooks/'), script);
        const localPath = resolve(root, script.slice(projectPlaceholder.length + 1));
        assert.ok(tracked.has(relative(root, localPath).replaceAll('\\', '/')), script);
        const result = spawnSync(process.execPath, [localPath, ...args], {
            cwd, env, input: JSON.stringify(input), encoding: 'utf8', timeout: 10_000,
        });
        assert.ifError(result.error);
        assert.equal(result.status, 0, result.stderr);
        assert.equal(result.stderr, '');
        return result.stdout.trim();
    }

    for (const [event, groups] of Object.entries(settings.hooks)) {
        for (const { matcher, hooks } of groups) {
            for (const hook of hooks) {
                await t.test(`${event} ${matcher || '(all)'}`, () => {
                    assert.equal(hook.type, 'command');
                    assert.equal(hook.command, 'node');
                    assert.equal(hook.args.length, 1);
                    const [script] = hook.args;
                    const name = basename(script, '.js');
                    assert.equal(run(script, ['--selfcheck'], {}), `ok ${name}`);
                    const output = run(script, [], {
                        cwd,
                        session_id: 'fft-hook-test',
                        hook_event_name: event,
                        source: 'startup',
                        reason: 'other',
                        prompt: 'Check the project',
                        tool_name: matcher?.split('|')[0],
                        tool_use_id: 'fft-hook-test-tool',
                        tool_input: { file_path: join(root, '.wolf/config.json'), command: 'git status --short' },
                        tool_response: { stdout: '' },
                    });
                    if (output) assert.doesNotThrow(() => JSON.parse(output));

                    // hookMain can exit successfully after an internal error.
                    const heartbeat = JSON.parse(readFileSync(join(root, '.wolf/hooks/_heartbeat.json'), 'utf8'))[name];
                    assert.ok(heartbeat?.last_ok, JSON.stringify(heartbeat));
                    assert.equal(heartbeat.consecutive_failures, 0, JSON.stringify(heartbeat));
                });
            }
        }
    }

    await t.test('status line resolves its script in the checkout', () => {
        assert.equal(settings.statusLine.type, 'command');
        const command = /^node "([^"]+)"$/.exec(settings.statusLine.command);
        assert.ok(command, settings.statusLine.command);
        run(command[1], [], { cwd, session_id: 'fft-hook-test' });
    });
});

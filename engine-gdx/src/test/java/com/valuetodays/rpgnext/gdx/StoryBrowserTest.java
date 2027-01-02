package com.valuetodays.rpgnext.gdx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StoryBrowserTest {
    @Test void externalReportLinksStayInsideDocumentAndNeverBorrowCoverage(@TempDir Path temp) throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(temp);
        var index = StoryIndex.from(bundle);
        String html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("外置包未执行正式版路线"));
        assertFalse(html.contains("读档检查点　9/9"));
        assertFalse(html.contains("data-example="));
        assertFalse(html.contains("./gradlew storyReplay"));
        assertFalse(html.contains("<!--REPORT-->"));
        assertFalse(html.contains("https://"));
        assertFalse(html.contains("http://"));
        assertTrue(html.contains("default-src 'none'"));
        assertEquals(index.nodes().size(), html.split("<article data-event=", -1).length - 1);
        var jumps = Pattern.compile("data-jump='([^']+)'").matcher(html);
        int links = 0;
        while (jumps.find()) {
            assertTrue(html.contains("<article data-event='" + jumps.group(1) + "'"), jumps.group(1));
            links++;
        }
        assertTrue(links >= 2 * index.links().size());
    }

    @Test void authoredTextCannotEndAnAttributeOrIntroduceMarkup() {
        assertEquals("&lt;/script&gt;&amp;&quot;&#39;", StoryBrowser.esc("</script>&\"'"));
    }

    // Optional outside hosted Windows. Never inspect or reuse a player's browser profile.
    static void checkInChrome(Path temp, String html) throws Exception {
        if (!"true".equals(System.getenv("GITHUB_ACTIONS")) || !"Windows".equals(System.getenv("RUNNER_OS"))) {
            return;
        }
        Path browser = Path.of(System.getenv("ProgramFiles"), "Google", "Chrome", "Application", "chrome.exe");
        if (!Files.isRegularFile(browser)) {
            System.out.println("STORY_DOM_UNAVAILABLE: no hosted Chrome");
            return;
        }
        String probe = """
            <script>
            (() => {
              const require = (ok, label) => {
                if (!ok) {
                  throw Error(label);
                }
              };
              const input = document.querySelector('#q');
              input.value = 'child_helped';
              input.dispatchEvent(new Event('input'));
              require(document.querySelectorAll('.entry:not([hidden])').length > 1, 'flag filter');
              openEntry('M03/patient_scene');
              const first = document.querySelector('article:not([hidden])');
              require(first.dataset.event === 'M03/patient_scene', 'jump');
              require(first.textContent.includes('演出时间线'), 'timeline');
              require(first.querySelector('.step.line').textContent.includes('等待输入'), 'input note');
              first.querySelector('.speech').click();
              require(first.classList.contains('onlyLines'), 'speech');
              first.querySelector('[data-jump="M02/night_scene"]').click();
              fromHash();
              require(document.querySelector('article:not([hidden])').dataset.event === 'M02/night_scene', 'edge');
              document.querySelector('[data-tab="coverage"]').click();
              fromHash();
              require(!document.querySelector('#coverage').hidden, 'tab');
              document.querySelector('#gaps').click();
              require(document.querySelector('#coverage').classList.contains('gaps'), 'gaps');
              openEntry('M04/kite_tree');
              const kite=document.querySelector('article:not([hidden]) .replay');
              require(kite.dataset.example==='kite','kite guide');
              kite.querySelector('.select-run').click();
              require(window.getSelection().toString()===kite.querySelector('.runline code').textContent,'select command');
              openEntry('M05/warehouse_battle_both');
              const guide=document.querySelector('article:not([hidden]) .replay');
              require(guide.dataset.example==='warehouse-both','both guide');
              guide.querySelector('summary').click();
              const field=guide.querySelector('input');
              require(guide.querySelector('details').open,'show example');
              guide.querySelector('.go-line').click();
              require(guide.querySelector('li[aria-current]').textContent==='enter warehouse_battle warehouse_battle_both','trigger');
              field.value='15';
              guide.querySelector('.go-line').click();
              require(guide.querySelectorAll('li[aria-current]').length===1,'single highlight');
              require(guide.querySelector('li[aria-current]').textContent==='battle chapter_hired','battle line');
              openEntry('M05/warehouse_battle_none');
              require(!document.querySelector('article:not([hidden]) .replay[data-example]'),'no borrowed guide');
              const none=document.querySelector('article:not([hidden]) .replay');
              require(none.dataset.fileReplay==='warehouse-none','own script');
              openEntry('M03/q02_confirm');
              const counter=document.querySelector('article:not([hidden]) .replay');
              counter.querySelector('summary').click();
              counter.querySelector('.go-line').click();
              require(counter.querySelector('li[aria-current]').textContent.startsWith('dispatchHere q02_confirm:'),'counter');
              document.body.setAttribute('data-result','story-pass');
            })();
            </script>
            """;
        var page = Files.writeString(temp.resolve("story.html"), html.replace("</body>", probe + "</body>"));
        var dump = temp.resolve("dom.html");
        var process = new ProcessBuilder(browser.toString(), "--headless", "--disable-gpu",
            "--no-first-run", "--disable-background-networking", "--user-data-dir=" + temp.resolve("profile"),
            "--dump-dom", page.toUri().toASCIIString())
            .redirectOutput(dump.toFile()).redirectError(temp.resolve("chrome.log").toFile()).start();
        try {
            assertTrue(process.waitFor(45, TimeUnit.SECONDS), "Timed out inspecting local story report");
            assertEquals(0, process.exitValue());
            assertTrue(Files.readString(dump).contains("data-result=\"story-pass\""), "Story DOM smoke");
            System.out.println("STORY_DOM_PASS");
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                assertTrue(process.waitFor(5, TimeUnit.SECONDS), "Chrome did not terminate");
            }
            // Windows may keep inherited redirect handles open in a child after --dump-dom exits.
            // Retry cleanup only. Never retry an assertion or suppress a persistent lock.
            releaseRedirect(dump);
            releaseRedirect(temp.resolve("chrome.log"));
        }
    }

    private static void releaseRedirect(Path file) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (true) {
            try {
                Files.deleteIfExists(file);
                return;
            } catch (java.nio.file.FileSystemException locked) {
                if (System.nanoTime() >= deadline) {
                    throw locked;
                }
                Thread.sleep(100);
            }
        }
    }
}

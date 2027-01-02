package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import static com.valuetodays.rpgnext.gdx.StoryCoverage.Metric.*;

/** One self-contained offline document. Content is always escaped, never executable. */
final class StoryBrowser {
    private final StoryContentBundle bundle;
    private final StoryIndex index;
    private final StoryCoverage coverage;
    private final List<ReplayExample> examples;
    private final List<StoryAudit.Finding> findings;
    private final List<StoryAccess.Risk> risks;
    private final StringBuilder out = new StringBuilder();

    StoryBrowser(StoryContentBundle bundle, StoryIndex index, StoryCoverage coverage) {
        this(bundle, index, coverage, List.of());
    }

    // Only this entry point binds examples. A copied revision or matching event ID is not provenance.
    static StoryBrowser bundled(Path work) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var index = StoryIndex.from(bundle);
        var coverage = StoryCoverage.run(bundle, index, work);
        return new StoryBrowser(bundle, index, coverage, List.of(ReplayExample.values()));
    }

    StoryCoverage coverage() {
        return coverage;
    }

    private StoryBrowser(StoryContentBundle bundle, StoryIndex index, StoryCoverage coverage, List<ReplayExample> examples) {
        this.examples = examples;
        this.bundle = bundle;
        this.index = index;
        this.coverage = coverage;
        var combined = new java.util.ArrayList<>(StoryAudit.check(bundle, index));
        combined.addAll(StoryBattleRisk.check(bundle, index));
        findings = List.copyOf(combined);
        risks = StoryAccess.check(bundle, index);
    }

    static String esc(Object value) {
        return String.valueOf(value).replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private void put(String... values) {
        for (String value : values) {
            out.append(value);
        }
    }

    private void jump(String key, String label) {
        put("<button class='link' data-jump='", esc(key), "'>", esc(label), "</button>");
    }

    private void query(String flag) {
        put("<button class='link' data-query='", esc(flag), "'>", esc(flag), "</button>");
    }

    private String routes(java.util.Set<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return "未观测";
        }
        return String.join(" · ", ids.stream().map(id -> StoryCoverage.ROUTES.getOrDefault(id, StoryCoverage.PROBES.get(id))).toList());
    }

    String render() throws Exception {
        out.setLength(0);
        put("<header><div><small>RPG NEXT　/　STORY</small><h1>剧情浏览器</h1></div><div class='version'>",
            esc(bundle.manifest().revision()), "<br>", String.valueOf(bundle.manifest().maps().size()), " 张地图　",
            String.valueOf(index.nodes().size()), " 个事件　", String.valueOf(index.links().size()), " 条关联</div></header>",
            "<nav><button data-tab='events'>事件与对白</button><button data-tab='tasks'>主线与支线</button>",
            "<button data-tab='audit'>复查 ", String.valueOf(findings.size()), " · 地图 ", String.valueOf(risks.size()),
            "</button><button data-tab='coverage'>路线覆盖</button></nav>");
        directory();
        tasks();
        audit();
        metrics();
        try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/story-browser/page.html"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("<!--REPORT-->", out.toString());
        }
    }

    private void directory() throws java.io.IOException {
        put("<section id='events'><aside><input id='q' type='search' aria-label='查找事件' placeholder='搜索事件、对白、标记…'>",
            "<select id='map' aria-label='地图'><option value=''>全部地图</option>");
        new TreeMap<>(bundle.chapter().views()).forEach((id, view) ->
            put("<option value='", esc(id), "'>", esc(id), "　", esc(view.name()), "</option>"));
        put("</select><select id='actor' aria-label='演员'><option value=''>全部演员及身份</option>");
        var actors = new TreeSet<String>();
        index.nodes().values().forEach(n -> actors.addAll(n.actors()));
        actors.forEach(id -> put("<option>", esc(id), "</option>"));
        put("</select><div class='bar'><span id='count' aria-live='polite'></span><button id='reset'>清除筛选</button></div>",
            "<div id='list'>");
        for (var n : index.nodes().values()) {
            put("<button class='entry' data-key='", esc(n.key()), "' data-map='", esc(n.map()), "'><small>",
                esc(n.map()), "　", esc(bundle.chapter().views().get(n.map()).name()), "</small><br>",
                esc(n.event().id()), "</button>");
        }
        put("</div></aside><main><div id='empty' hidden>没有匹配的事件，请调整筛选条件。</div>");
        for (var n : index.nodes().values()) {
            detail(n);
        }
        put("</main></section>");
    }

    private static String condition(Condition c) {
        return switch (c) {
            case FlagCondition a -> (a.expected() ? "FLAG_TRUE:" : "FLAG_FALSE:") + a.flagId();
            case ActorInRegion a -> "REGION:" + a.regionId();
            case PartyMemberCondition a -> (a.expected() ? "PARTY_HAS:" : "PARTY_LACKS:") + a.characterId();
            case MoneyCondition a -> (a.atLeast() ? "MONEY_AT_LEAST:" : "MONEY_BELOW:") + a.amount();
            case ItemCondition a -> (a.atLeast() ? "ITEM_AT_LEAST:" : "ITEM_BELOW:") + a.itemId() + ":" + a.quantity();
            case com.valuetodays.rpgnext.core.event.StoryStateCondition state -> state.toString();
            case VariableCondition v -> v.toString();
            case When w -> "when=(" + w.source() + ")";
            case HeroEquipmentCondition a -> "ifequip " + a.itemId();
        };
    }

    private void replay(ReplayExample example) throws java.io.IOException {
        var lines = example.lines();
        int start = ReplayExample.lineOf(lines, example.trigger);
        int fight = ReplayExample.lineOf(lines, "battle " + example.encounter);
        guide("data-example", example.id, example.start, example.prerequisites, example.command(),
            lines, start, "战斗", fight);
    }

    private void guide(String attribute, String id, String title, String precondition, String command,
                       List<String> lines, int start, String label, int milestone) {
        put("<div class='replay' ", attribute, "='", esc(id), "'><h3>重放样例 · ", esc(title),
            "</h3><p>", esc(precondition), "</p>",
            "<small>在仓库根目录运行 · 仅使用内置内容与临时存档</small>",
            "<div class='runline'><code>", esc(command), "</code>",
            "<button type='button' class='select-run'>选中命令</button></div>",
            "<details><summary>", esc(id + ".story"), "　触发 L", String.valueOf(start),
            " · ", esc(label), " L", String.valueOf(milestone), "</summary>",
            "<div class='locator'><label>报错行 <input type='number' required min='1' max='", String.valueOf(lines.size()),
            "' value='", String.valueOf(start), "'></label><button type='button' class='go-line'>定位</button>",
            "<small>含注释及空行</small></div><ol>");
        for (int i = 0; i < lines.size(); i++) {
            put(i + 1 == start || i + 1 == milestone ? "<li class='milestone'>" : "<li>",
                "<code>", esc(lines.get(i)), "</code></li>");
        }
        put("</ol></details></div>");
    }

    private void detail(StoryIndex.Node n) throws java.io.IOException {
        var event = n.event();
        put("<article data-event='", esc(n.key()), "' hidden><small>", esc(n.map()), "　",
            esc(bundle.chapter().views().get(n.map()).name()), "　/　优先级 ", String.valueOf(event.priority()),
            "　", esc(event.repeat()), "</small><h2>", esc(event.id()), "</h2>",
            "<div class='meta'><b>触发</b><span>", esc(event.triggers()), "</span><b>条件</b><span>",
            event.conditions().isEmpty() ? "无附加条件" : esc(String.join("; ", event.conditions().stream().map(StoryBrowser::condition).toList())), "</span><b>演员</b><span>");
        for (String id : n.actors()) {
            put("<button class='link' data-actor='", esc(id), "'>", esc(id), "</button>");
        }
        put("</span><b>提交校验</b><span>", esc(n.guards()), "</span><b>可能写入</b><span>", esc(n.writes()), "</span>");
        for (var group : bundle.chapter().catalog().map(n.map()).obstacleGroups()) {
            put("<b>动态障碍</b><span>", esc(group.id()), " ", esc(group.tiles()), " ",
                esc(group.flag()), " = ", esc(group.blockedWhen()), " 时阻挡，初始",
                group.blockedWhen() ? "开放" : "关闭", "。静态可达仅表示潜在通路。</span>");
        }
        for (var step : n.steps()) {
            if (step.action() instanceof SetObstacle change) {
                put("<b>SET_OBSTACLE</b><span>", esc(change.obstacleId()),
                    change.blocked() ? " 关闭" : " 开放", "</span>");
            }
        }
        var variables = new TreeSet<String>();
        n.variableReads().forEach(v -> variables.add(v.id()));
        n.variableWrites().forEach(v -> variables.add(v.change().id()));
        for (String id : variables) {
            var def = bundle.chapter().catalog().variables().require(id);
            put("<b>整数变量</b><span>", esc(id), " 初值 ", esc(def.initial()), " 范围 ",
                esc(def.min()), " … ", esc(def.max()), "</span>");
        }
        if (coverage != null) {
            put("<b>完成路线</b><span>", esc(routes(coverage.rows(EVENT).get(n.key()))), "</span>");
        }
        put("</div>");
        if (!examples.isEmpty()) {
            for (var file : ReplayFileGuide.values()) {
                if (file.key.equals(n.key())) {
                    var lines = file.lines();
                    guide("data-file-replay", file.id, file.start, file.prerequisites, file.command(), lines,
                        ReplayExample.lineOf(lines, file.trigger), file == ReplayFileGuide.COUNTER ? "交付" : "战斗",
                        ReplayExample.lineOf(lines, file.milestone));
                }
            }
        }
        for (var example : examples) {
            if (example.key.equals(n.key())) {
                replay(example);
            }
        }
        findings.stream().filter(w -> w.event().equals(n.key())).forEach(w ->
            put("<p class='warn'>", esc(w.code()), "　", esc(w.detail()), "</p>"));
        put("<h3>标记追查</h3>");
        var flags = new TreeSet<String>();
        for (var group : List.of(n.needs(), n.guards(), n.writes())) {
            group.forEach(flag -> flags.add(flag.id()));
        }
        n.possibleFlags().forEach(flag -> flags.add(flag.id()));
        if (flags.isEmpty()) {
            put("无直接读写");
        }
        flags.forEach(this::query);
        put("<div class='edges'>");
        edgeList("可能的来源 →", index.incoming(n.key()), true);
        edgeList("→ 可能的后续", index.outgoing(n.key()), false);
        var timeline = StoryTimeline.inspect(n);
        put("</div><h3>演出时间线</h3><p class='muted'>配置顺序与并行起点，分支独立。末态只检查顶层操作，未计时或推断实际画面。</p>");
        for (var note : timeline.review()) {
            put("<p class='warn'>", esc(note), "</p>");
        }
        put("<p class='muted'>按标记值与显式续接关联。多来源可能互斥，初始假值可以没有写入者。</p>",
            "<div class='bar'><h3>动作与对白</h3><label><input class='speech' type='checkbox'> 只看对白和选择</label></div>");
        for (var step : n.steps()) {
            var a = step.action();
            boolean speech = a instanceof Say || a instanceof ConfirmChoice || a instanceof DialogueChoice;
            put("<div class='step ", speech ? "line" : "command", "'><small>", esc(step.path()), "</small><div>");
            var note = timeline.notes().get(step.path());
            if (note != null) {
                put("<small>", esc(note), "</small><br>");
            }
            if (a instanceof Say say) {
                put("<b>", esc(say.speaker()), "</b>　", esc(say.text()));
            } else if (a instanceof DialogueChoice choice) {
                put("<b>选择</b>　", esc(choice.prompt()));
                if (choice.defaultId() != null) {
                    put("<br>默认　", esc(choice.defaultId()));
                }
                for (var option : choice.options()) {
                    put("<br>", esc(option.id()), "　", esc(option.label()));
                    if (option.when() != null) {
                        put("　", esc(option.when().source()), "　", esc(option.unavailable().name()));
                        if (option.reason() != null) {
                            put("　", esc(option.reason()));
                        }
                    }
                }
            } else if (a instanceof ConfirmChoice confirm) {
                put("<b>确认</b>　", esc(confirm.prompt()));
            } else if (a instanceof ResourceTransaction tx) {
                put("<b>RESOURCE_TRANSACTION</b>　原子提交（", String.valueOf(tx.spec().operations().size()), " 项）");
                for (var operand : StoryIndex.resourceOperands(step)) {
                    put("<br><small>", esc(operand.path()), "</small>　<code>", esc(operand.description()), "</code>");
                }
                if (tx.transition() != null) {
                    put("<br>守卫　", esc(new TreeMap<>(tx.transition().expected())),
                        "<br>更新　", esc(new TreeMap<>(tx.transition().updates())));
                }
            } else if (a instanceof StartBattle start) {
                put("<code>", esc(a), "</code>");
                for (var phase : bundle.base().battle().encounter(start.encounterId()).phases()) {
                    put("<br>阶段 <code>", esc(phase.id()), "</code>　", esc(phase.trigger()));
                    if (phase.message() != null) {
                        put("　", esc(phase.message()));
                    }
                    if (phase.target() != null) {
                        put("　", esc(phase.target()), " HP ≤ ", esc(phase.percent()), "%");
                    }
                    put("　敌人 ", esc(phase.enemies().stream().map(e -> e.definition().id()).toList()),
                        "　HP +", esc(phase.restoreHp()), "　MP +", esc(phase.restoreMp()), "　", esc(phase.cleanse()));
                }
            } else if (a instanceof Parallel group) {
                put("并行演出　", String.valueOf(group.steps().size()), " 步");
            } else {
                put("<code>", esc(a), "</code>");
            }
            put("</div></div>");
        }
        put("</article>");
    }

    private void edgeList(String title, List<StoryIndex.Link> edges, boolean incoming) {
        put("<details", edges.size() < 6 ? " open" : "", "><summary>", title, "　", String.valueOf(edges.size()), "</summary>");
        for (var link : edges) {
            String key = incoming ? link.from() : link.to();
            put("<div>");
            jump(key, key);
            put("<small>", esc(link.via()), "</small></div>");
        }
        put("</details>");
    }

    private void tasks() {
        put("<section id='tasks' hidden><h2>任务与剧情物品</h2><p>点击进度标记，在全部事件里追查读写。</p>");
        for (var task : bundle.chapter().journal().tasks()) {
            put("<div class='card'><small>", task.main() ? "主线" : "支线", "　", esc(task.id()), "</small><h3>",
                esc(task.name()), "</h3>");
            if (task.startFlag() != null) {
                put("开始　");
                query(task.startFlag());
            }
            if (task.plan() != null) {
                if (task.plan().failure() != null) {
                    put("失败　");
                    query(task.plan().failure());
                }
                put("<ol>");
                int index = 0;
                for (var stage : task.plan().stages()) {
                    String rule = switch (stage.rule()) {
                        case ALL -> "全部完成";
                        case ANY -> "至少一项";
                        case ONE -> "互斥单选";
                    };
                    put("<li>", stage.rule().name(), "　", rule, "<ul>");
                    for (String id : stage.flags()) {
                        put("<li>", esc(task.steps().get(index++).objective()), "　");
                        query(id);
                        put("</li>");
                    }
                    put("</ul></li>");
                }
                put("</ol></div>");
                continue;
            }
            put("<ol>");
            for (var step : task.steps()) {
                put("<li>", esc(step.objective()), "　");
                query(step.doneFlag());
                put("</li>");
            }
            put("</ol></div>");
        }
        for (var item : bundle.chapter().journal().items()) {
            put("<div class='row'><b>", esc(item.name()), "　", esc(item.id()), "</b><div>取得 ");
            query(item.acquiredFlag());
            if (item.releasedFlag() != null) {
                put("交出 ");
                query(item.releasedFlag());
            }
            put("</div></div>");
        }
        put("</section>");
    }

    private void audit() {
        put("<section id='audit' hidden><h2>静态复查</h2><p>以下为可能的风险。标记复用、战后调查与可选分支都可能构成环路。点击定位原事件。</p>");
        if (findings.isEmpty()) {
            put("<p>未发现当前规则覆盖的风险。</p>");
        }
        for (var w : findings) {
            put("<div class='row'><b>", esc(w.code()), "</b><div>");
            if (index.nodes().containsKey(w.event())) {
                jump(w.event(), w.event());
            } else {
                put(esc(w.event()));
            }
            put("　", esc(w.detail()));
            if (coverage != null && coverage.rows(EVENT).containsKey(w.event())) {
                put("<br>完成回执　", esc(routes(coverage.rows(EVENT).get(w.event()))));
            }
            put("</div></div>");
        }
        put("<h2>地图交互复查</h2><p>按所有出生点、静态碰撞和四方向邻格计算。演员使用初始锚点，",
            "静态分析只显示潜在通路，未模拟动态障碍、移动和剧情状态。经过自动触发区时，是否触发取决于当时的条件。每条只对应一个触发入口。</p>");
        if (risks.isEmpty()) {
            put("<p>未发现静态交互障碍。</p>");
        }
        for (var risk : risks) {
            put("<div class='row'><b>", risk.result().name(), "</b><div>");
            jump(risk.event(), risk.event());
            put("　", esc(risk.detail()));
            if (coverage != null) {
                put("<br>事件完成回执　", esc(routes(coverage.rows(EVENT).get(risk.event()))));
            }
            put("</div></div>");
        }
        put("</section>");
    }

    private void metrics() {
        put("<section id='coverage' hidden><h2>路线覆盖</h2>");
        if (coverage == null) {
            put("<p>外置包未执行正式版路线，暂无覆盖数据。</p></section>");
            return;
        }
        put("<p>统计八条通关路线与独立片段。片段不计为通关，未观测不代表不可达。展开可查看每项的观测来源。</p>",
            "<label><input type='checkbox' id='gaps'> 仅显示未观测项</label>");
        for (var metric : StoryCoverage.Metric.values()) {
            var rows = coverage.rows(metric);
            put("<details class='card'><summary>", metric.label, "　", coverage.summary(metric),
                "　<progress max='", Integer.toString(Math.max(1, rows.size())), "' value='",
                Long.toString(coverage.count(metric)), "'></progress></summary>");
            for (var entry : rows.entrySet()) {
                String id = entry.getKey();
                put("<div class='row ", entry.getValue().isEmpty() ? "miss" : "hit", "'><div>");
                if (metric == EVENT || metric == BRANCH || metric == BATTLE) {
                    String key = metric == BRANCH ? id.substring(0, id.indexOf('#'))
                        : metric == BATTLE ? id.substring(0, id.lastIndexOf('/')) : id;
                    jump(key, id);
                } else {
                    put(esc(id));
                }
                put("</div><small>", esc(routes(entry.getValue())), "</small></div>");
            }
            put("</details>");
        }
        put("</section>");
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 1) {
            throw new IllegalArgumentException("Expected [--f12-08 or external content-pack directory]");
        }
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        Path work = Files.createTempDirectory("rpg-story-report-");
        try {
            boolean trial = args.length == 1 && args[0].equals("--f12-08");
            Path source = args.length == 0 || trial ? null : Path.of(args[0]).toRealPath();
            String html;
            if (args.length == 0) {
                html = bundled(work).render();
            } else {
                var bundle = trial ? StoryCleanup.candidate(work.resolve("candidate")) : StoryContentBundle.load(source);
                var index = StoryIndex.from(bundle);
                var coverage = trial ? StoryCoverage.run(bundle, index, work) : null;
                html = new StoryBrowser(bundle, index, coverage).render();
            }
            Path output = Path.of("engine-gdx/build/reports/story",
                trial ? "f12-08.html" : source == null ? "index.html" : "external.html").toAbsolutePath().normalize();
            if (source != null && output.startsWith(source)) {
                throw new IllegalArgumentException("Refusing to write inside input pack");
            }
            Files.createDirectories(output.getParent());
            Files.writeString(output, html, StandardCharsets.UTF_8);
            System.out.println("STORY_BROWSER=" + output);
        } finally {
            try (var paths = Files.walk(work)) {
                for (var file : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }
}

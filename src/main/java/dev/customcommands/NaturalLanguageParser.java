package dev.customcommands;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 中文口语 → 原版 Minecraft 命令的解析引擎（纯 Java，不依赖 Minecraft 类，各版本通用）。
 *
 * <p>解析策略：关键词 + 规则匹配，按优先级依次尝试天气、时间、游戏模式、难度、效果、
 * 清空、传送、召唤、击杀，最后兜底为"给物品"。词典来自 {@link ChineseDictionary}。
 */
public final class NaturalLanguageParser {

    public static final class ParseResult {
        public final boolean success;
        public final String command;   // 原版命令（不含 /），多条用 ; 分隔
        public final String feedback;  // 给玩家的中文反馈
        public final String reason;    // 失败原因

        private ParseResult(boolean success, String command, String feedback, String reason) {
            this.success = success;
            this.command = command;
            this.feedback = feedback;
            this.reason = reason;
        }

        public static ParseResult ok(String command, String feedback) {
            return new ParseResult(true, command, feedback, null);
        }

        public static ParseResult fail(String reason) {
            return new ParseResult(false, null, null, reason);
        }
    }

    private static final Pattern ARABIC = Pattern.compile("(\\d+)");
    private static final Pattern THREE_COORDS = Pattern.compile(
            "(-?\\d+(?:\\.\\d+)?)\\s+(-?\\d+(?:\\.\\d+)?)\\s+(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern CN_NUMBER = Pattern.compile("[零一二两三四五六七八九十百千]+");

    private static final Map<Character, Integer> CN_DIGITS = Map.ofEntries(
            Map.entry('零', 0), Map.entry('一', 1), Map.entry('二', 2), Map.entry('两', 2),
            Map.entry('三', 3), Map.entry('四', 4), Map.entry('五', 5), Map.entry('六', 6),
            Map.entry('七', 7), Map.entry('八', 8), Map.entry('九', 9));

    private static final Map<String, String> TIME_VALUES = new LinkedHashMap<>();
    private static final Map<String, String> WEATHER_VALUES = new LinkedHashMap<>();
    private static final Map<String, String> GAMEMODE_VALUES = new LinkedHashMap<>();
    private static final Map<String, String> DIFFICULTY_VALUES = new LinkedHashMap<>();

    static {
        TIME_VALUES.put("白天", "day"); TIME_VALUES.put("正午", "day"); TIME_VALUES.put("中午", "day");
        TIME_VALUES.put("夜晚", "night"); TIME_VALUES.put("黑夜", "night");
        TIME_VALUES.put("午夜", "night"); TIME_VALUES.put("晚上", "night");
        TIME_VALUES.put("黎明", "dawn"); TIME_VALUES.put("清晨", "dawn"); TIME_VALUES.put("早上", "dawn");
        TIME_VALUES.put("黄昏", "dusk"); TIME_VALUES.put("傍晚", "dusk"); TIME_VALUES.put("日落", "dusk");

        WEATHER_VALUES.put("晴天", "clear"); WEATHER_VALUES.put("停雨", "clear");
        WEATHER_VALUES.put("无雨", "clear"); WEATHER_VALUES.put("放晴", "clear");
        WEATHER_VALUES.put("下雨", "rain"); WEATHER_VALUES.put("雨天", "rain"); WEATHER_VALUES.put("下雨了", "rain");
        WEATHER_VALUES.put("雷暴", "thunder"); WEATHER_VALUES.put("打雷", "thunder"); WEATHER_VALUES.put("雷雨", "thunder");

        GAMEMODE_VALUES.put("创造模式", "creative"); GAMEMODE_VALUES.put("创造", "creative");
        GAMEMODE_VALUES.put("生存模式", "survival"); GAMEMODE_VALUES.put("生存", "survival");
        GAMEMODE_VALUES.put("冒险模式", "adventure"); GAMEMODE_VALUES.put("冒险", "adventure");
        GAMEMODE_VALUES.put("旁观模式", "spectator"); GAMEMODE_VALUES.put("旁观者", "spectator");
        GAMEMODE_VALUES.put("旁观", "spectator");

        DIFFICULTY_VALUES.put("和平", "peaceful"); DIFFICULTY_VALUES.put("简单", "easy");
        DIFFICULTY_VALUES.put("普通", "normal"); DIFFICULTY_VALUES.put("困难", "hard");
    }

    private static final int MAX_SUMMON = 64;

    private NaturalLanguageParser() {
    }

    public static ParseResult parse(String input) {
        if (input == null) {
            return ParseResult.fail("内容为空");
        }
        String text = normalize(input);
        if (text.isEmpty()) {
            return ParseResult.fail("内容为空");
        }

        // 1. 天气（整句可能就是"下雨"）
        for (Map.Entry<String, String> e : WEATHER_VALUES.entrySet()) {
            if (text.contains(e.getKey())) {
                return ParseResult.ok("weather " + e.getValue(), "天气已设为" + e.getKey());
            }
        }

        // 2. 时间
        if (text.contains("时间") || containsAny(text, "白天", "正午", "夜晚", "黑夜", "午夜",
                "黎明", "黄昏", "早上", "晚上", "傍晚", "中午")) {
            String value = matchValue(text, TIME_VALUES);
            if (value == null) {
                Matcher m = ARABIC.matcher(text);
                if (m.find()) {
                    value = m.group(1);
                }
            }
            if (value != null) {
                return ParseResult.ok("time set " + value, "时间已设为 " + value);
            }
            return ParseResult.fail("想设置什么时间？试试：白天 / 夜晚 / 1000");
        }

        // 3. 游戏模式
        if (containsAny(text, "创造", "生存", "冒险", "旁观") || text.contains("模式")) {
            String value = matchValue(text, GAMEMODE_VALUES);
            if (value != null) {
                String target = parseTarget(text);
                return ParseResult.ok("gamemode " + value + " " + target, "游戏模式已切换为 " + value);
            }
        }

        // 4. 难度
        if (text.contains("难度") || containsAny(text, "和平", "简单", "困难")) {
            String value = matchValue(text, DIFFICULTY_VALUES);
            if (value != null) {
                return ParseResult.ok("difficulty " + value, "难度已设为 " + value);
            }
        }

        // 5. 效果
        if (containsAny(text, "治疗", "回血", "加血", "隐身", "加速", "效果", "药水")) {
            return parseEffect(text);
        }

        // 6. 清空背包
        if (containsAny(text, "清空背包", "清除背包", "清背包", "清理背包", "清空物品", "清空")) {
            return ParseResult.ok("clear " + parseTarget(text), "背包已清空");
        }

        // 7. 传送
        if (containsAny(text, "传送", "传送到", "把我传", "飞到", "移到")) {
            return parseTeleport(text);
        }

        // 8. 召唤生物
        if (containsAny(text, "召唤", "生成", "刷出", "刷一只", "刷个", "刷只", "召出")) {
            return parseSummon(text);
        }

        // 9. 击杀生物
        if (containsAny(text, "杀死", "杀掉", "干掉", "清理掉", "消灭")) {
            return parseKill(text);
        }

        // 10. 兜底：给物品
        return parseGive(text);
    }

    // ---- 各动作解析 ----

    private static ParseResult parseGive(String text) {
        String item = longestMatch(text, ChineseDictionary.itemKeysByLengthDesc());
        if (item == null) {
            if (containsAny(text, "给", "我要", "来点", "弄点", "发", "送")) {
                return ParseResult.fail("不认识这个物品，试试：钻石 / 苹果 / 末影珍珠");
            }
            return ParseResult.fail("无法理解这句话，试试：给我钻石 / 召唤末影龙 / 设置时间白天");
        }
        String id = ChineseDictionary.lookupItem(item);
        int count = parseCount(text, 1);
        if (count < 1) count = 1;
        if (count > 6400) count = 6400; // 防止超大数
        String target = parseTarget(text);
        return ParseResult.ok("give " + target + " " + id + " " + count,
                "已给予 " + count + " 个 " + item);
    }

    private static ParseResult parseSummon(String text) {
        String entity = longestMatch(text, ChineseDictionary.entityKeysByLengthDesc());
        if (entity == null) {
            return ParseResult.fail("想召唤什么？试试：末影龙 / 僵尸 / 村民");
        }
        String id = ChineseDictionary.lookupEntity(entity);
        int count = parseCount(text, 1);
        if (count < 1) count = 1;
        if (count > MAX_SUMMON) {
            count = MAX_SUMMON;
        }
        String single = "summon " + id + " ~ ~ ~";
        StringBuilder command = new StringBuilder(single);
        for (int i = 1; i < count; i++) {
            command.append(";").append(single);
        }
        return ParseResult.ok(command.toString(),
                count == 1 ? "已召唤 1 只 " + entity : "已召唤 " + count + " 只 " + entity);
    }

    private static ParseResult parseTeleport(String text) {
        Matcher m = THREE_COORDS.matcher(text);
        if (m.find()) {
            String x = m.group(1), y = m.group(2), z = m.group(3);
            return ParseResult.ok("tp " + parseTarget(text) + " " + x + " " + y + " " + z,
                    "已传送到 " + x + " " + y + " " + z);
        }
        return ParseResult.fail("请提供坐标，例如：传送到 0 64 0");
    }

    private static ParseResult parseKill(String text) {
        String entity = longestMatch(text, ChineseDictionary.entityKeysByLengthDesc());
        if (entity == null) {
            return ParseResult.fail("想击杀什么生物？试试：僵尸 / 苦力怕");
        }
        String id = ChineseDictionary.lookupEntity(entity);
        return ParseResult.ok("kill @e[type=" + id + "]", "已清除所有 " + entity);
    }

    private static ParseResult parseEffect(String text) {
        int seconds = parseCount(text, 60);
        if (seconds < 1) seconds = 60;
        if (seconds > 1000000) seconds = 1000000;
        String target = parseTarget(text);

        if (containsAny(text, "治疗", "回血", "加血")) {
            return ParseResult.ok("effect give " + target + " instant_health 1 0 true", "已治疗");
        }
        if (text.contains("隐身")) {
            return ParseResult.ok("effect give " + target + " invisibility " + seconds + " 0 true",
                    "已隐身 " + seconds + " 秒");
        }
        if (text.contains("加速") || text.contains("速度")) {
            return ParseResult.ok("effect give " + target + " speed " + seconds + " 0 true",
                    "已加速 " + seconds + " 秒");
        }
        if (text.contains("力量") || text.contains("攻击")) {
            return ParseResult.ok("effect give " + target + " strength " + seconds + " 0 true",
                    "已获得力量 " + seconds + " 秒");
        }
        // 匹配效果词典（尽可能全）
        String name = longestMatch(text, ChineseDictionary.effectKeysByLengthDesc());
        if (name != null) {
            String id = ChineseDictionary.lookupEffect(name);
            return ParseResult.ok("effect give " + target + " " + id + " " + seconds + " 0 true",
                    "已给予 " + name + " 效果 " + seconds + " 秒");
        }
        return ParseResult.fail("想要什么效果？试试：隐身 / 加速 / 治疗");
    }

    // ---- 辅助 ----

    private static String normalize(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '０' && c <= '９') {
                sb.append((char) (c - '０' + '0'));
            } else if (c == '　') {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        String text = sb.toString().trim();
        // 去掉首尾标点
        while (!text.isEmpty() && "。！？!?~～.,，;；".indexOf(text.charAt(text.length() - 1)) >= 0) {
            text = text.substring(0, text.length() - 1).trim();
        }
        while (!text.isEmpty() && "。！？!?~～".indexOf(text.charAt(0)) >= 0) {
            text = text.substring(1).trim();
        }
        return text;
    }

    private static boolean containsAny(String text, String... keys) {
        for (String key : keys) {
            if (text.contains(key)) {
                return true;
            }
        }
        return false;
    }

    private static String matchValue(String text, Map<String, String> map) {
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (text.contains(e.getKey())) {
                return e.getValue();
            }
        }
        return null;
    }

    /**
     * 在文本中找词典里最长的命中 key（避免"钻石剑"被"钻石"抢先匹配）。
     */
    private static String longestMatch(String text, java.util.List<String> keysDesc) {
        for (String key : keysDesc) {
            if (text.contains(key)) {
                return key;
            }
        }
        return null;
    }

    private static String parseTarget(String text) {
        if (containsAny(text, "所有人", "大家", "全部玩家", "全体", "每个玩家")) {
            return "@a";
        }
        return "@s";
    }

    private static int parseCount(String text, int def) {
        // 半组 / N 组
        if (text.contains("半组")) {
            return 32;
        }
        Matcher m = Pattern.compile("(\\d*)\\s*组").matcher(text);
        if (m.find()) {
            String num = m.group(1);
            int n = (num == null || num.isEmpty()) ? 1 : Integer.parseInt(num);
            return n * 64;
        }
        // 阿拉伯数字
        m = ARABIC.matcher(text);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
                // 继续尝试中文
            }
        }
        // 中文数字
        int cn = parseChineseNumber(text);
        return cn > 0 ? cn : def;
    }

    private static int parseChineseNumber(String text) {
        Matcher m = CN_NUMBER.matcher(text);
        if (!m.find()) {
            return -1;
        }
        return cnToInt(m.group());
    }

    private static int cnToInt(String s) {
        if (s == null || s.isEmpty()) {
            return -1;
        }
        int section = 0;
        int num = 0;
        boolean hasDigit = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (CN_DIGITS.containsKey(c)) {
                num = CN_DIGITS.get(c);
                hasDigit = true;
            } else if (c == '十') {
                section += (num == 0 ? 1 : num) * 10;
                num = 0;
            } else if (c == '百') {
                section += (num == 0 ? 1 : num) * 100;
                num = 0;
            } else if (c == '千') {
                section += (num == 0 ? 1 : num) * 1000;
                num = 0;
            } else {
                return -1;
            }
        }
        int total = section + num;
        return (hasDigit || total > 0) ? total : -1;
    }

    // ---- 供中文原版命令使用的查表方法（查不到时原样返回，兼容英文 id） ----

    public static String timeValueOrRaw(String value) {
        String mapped = TIME_VALUES.get(value);
        return mapped != null ? mapped : value;
    }

    public static String weatherValueOrRaw(String value) {
        String mapped = WEATHER_VALUES.get(value);
        return mapped != null ? mapped : value;
    }

    public static String gamemodeValueOrRaw(String value) {
        String mapped = GAMEMODE_VALUES.get(value);
        return mapped != null ? mapped : value;
    }

    public static String difficultyValueOrRaw(String value) {
        String mapped = DIFFICULTY_VALUES.get(value);
        return mapped != null ? mapped : value;
    }

    public static String itemIdOrRaw(String value) {
        String id = ChineseDictionary.lookupItem(value);
        return id != null ? id : value;
    }

    public static String entityIdOrRaw(String value) {
        String id = ChineseDictionary.lookupEntity(value);
        return id != null ? id : value;
    }

    public static String effectIdOrRaw(String value) {
        String id = ChineseDictionary.lookupEffect(value);
        return id != null ? id : value;
    }

    public static String enchantmentIdOrRaw(String value) {
        String id = ChineseDictionary.lookupEnchantment(value);
        return id != null ? id : value;
    }
}

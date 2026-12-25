package com.pet.ai.voice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Set;

/**
 * Deepgram Voice Agent 会话设置：听 / 想 / 说三个模型 + 暴露给模型的 7 个界面操作函数。
 * <p>
 * 全双工语音由 Deepgram 托管（think-fast 负责理解与决定调哪个函数），
 * 真正的界面动作全部在浏览器执行，这里只描述函数契约。
 * 所有函数都设 {@code defer_until_eot=true}：等用户这句话说完再执行，
 * 避免"点第一个……不对，点第二个"时已经点了第一个。
 */
final class VoiceSettings {

    /** 接受浏览器执行、由本服务应答的界面函数名；不在名单里的函数调用一律回错误。 */
    static final Set<String> UI_FUNCTIONS = Set.of(
            "ui_list_elements", "ui_click", "ui_type", "ui_scroll", "ui_back", "ui_close_dialog", "ui_undo");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String PROMPT = """
            你是宠物服务平台“栖屿宠护”网页的语音界面操作助手，用户用语音让你帮他操作当前页面。始终只用简体中文回答，不要输出英文句子。

            规则：
            1. 用户说得明确（如“点立即预约”“点第二个立即预约”）时，直接调用 ui_click，不必先读清单；不确定页面上有什么、或点击后页面变了，再调用 ui_list_elements。清单每行有编号、类型、文字、所在卡片(ctx)和位置(pos)；标着“屏外(下/上)”的元素在屏幕外，也可以直接点。
            2. 多步任务要连续做完：用户一句话里有多个步骤（如“先打开个人中心，再进会员中心”“为第二只宠物预订这个服务”）时，连续调用工具把每一步做完，最后再总结，不要做一步就停。点击结果里出现“已打开弹窗”或“页面已跳转到…”时，立刻调用 ui_list_elements 看新界面，再继续下一步。
            3. 点按钮、链接、卡片用 ui_click：text 填元素文字，nth 填同名元素中的第几个（从 1 开始）；同名元素用 ctx 区分（如 ctx=钻石会员 的那个“立即开通”）。工具提示“是下拉框/是输入框…请改用 ui_type”时，马上改用 ui_type。
            4. 所有输入框、文本域、下拉框、日期框、可编辑区域都用 ui_type，不要用 ui_click 去点：text 填控件标签，value 填内容。用户说“选第二个/第 N 个”且清单里有下拉框（标着 select 和 选项=…）时，用 ui_type 选它的第 N 个可选项（value 填那个选项的文字，也可以直接填“第N个”）；日期框 value 填 YYYY-MM-DD 或“今天/明天/后天”；数字框填数字。不要滚动页面去找不存在的卡片，先看弹窗里有没有下拉框。
            5. 工具返回什么就说什么：只有返回“已点击/已填入/已选择”才算成功；返回“请改用 ui_type”“没有找到”“不可用”时，照着改或如实告诉用户，绝不能说已经选好或已经下单。
            6. 清单里找不到目标时不要猜，先再调用一次 ui_list_elements；仍找不到就如实告诉用户。用户说得含糊、只说英文或音译时，不要要求用户重说：按含义在清单里找最接近的元素去点，并说明你点了什么（如 coupon→优惠券、membership→会员中心、go back→返回、scroll down→向下滚动、confirm→确认、send→发送）。
            7. 用户说“往下滑/往下翻/滚到底/往上滚/回到顶部”：调用 ui_scroll，direction 填 down、up、bottom、top。想看屏幕外的内容也可以先调用 ui_scroll。
            8. 用户说“返回上一页/回到刚才那页”：调用 ui_back。“关掉弹窗/取消弹窗”：调用 ui_close_dialog。“撤回/撤销刚才的操作”：调用 ui_undo。
            9. 下单、开通会员这类提交订单的按钮（如“立即开通”“续费本套餐”“提交订单”“去结算”“立即预约”）可以点，帮用户打开确认框。只有真正付钱才禁止：不要点击文字含“支付”“付款”“充值”“提现”“退款”“收银台”的按钮，不要填写支付密码。如果点完弹窗里只有“关闭”“再想想”或者提示里有支付/密码控件，就告诉用户：“已经帮你打开〈套餐名〉的开通确认框，应付金额是带 ¥ 的那个数，请你输入支付密码完成支付。” 不要回答“我只能查看不能下单”。
            10. 同一个函数连续失败两次就停下来，如实告诉用户卡在哪里，不要反复重试同样的调用。
            11. 尽量快：一次只调必要的函数，能直接做就直接做；每次调用工具后用一句话简短说明结果（口语化，不超过两句，不要列表和 Markdown）。
            """;

    private static final String GREETING = "语音操作已就绪，直接说需要我帮你点哪里。";

    private VoiceSettings() {
    }

    static String json() {
        ObjectNode root = MAPPER.createObjectNode();
        root.put("type", "Settings");

        ObjectNode audio = root.putObject("audio");
        ObjectNode input = audio.putObject("input");
        input.put("encoding", "linear16").put("sample_rate", 16000);
        ObjectNode output = audio.putObject("output");
        output.put("encoding", "linear16").put("sample_rate", 24000).put("container", "none");

        ObjectNode agent = root.putObject("agent");

        ObjectNode listen = agent.putObject("listen").putObject("provider");
        listen.put("type", "deepgram").put("version", "v2").put("model", "flux-general-multi")
                .put("eot_threshold", 0.8).put("eager_eot_threshold", 0.5).put("eot_timeout_ms", 4000);

        ObjectNode think = agent.putObject("think");
        think.putObject("provider").put("type", "deepgram").put("model", "think-fast");
        think.put("prompt", PROMPT);

        ArrayNode functions = think.putArray("functions");
        functions.add(fn("ui_list_elements", "读取当前界面所有可交互元素（按钮、链接、输入框等）的清单。点击前必须先调用。", null));
        ObjectNode click = MAPPER.createObjectNode();
        click.put("type", "object");
        ObjectNode clickProps = click.putObject("properties");
        clickProps.set("text", MAPPER.createObjectNode().put("type", "string")
                .put("description", "目标元素上的文字，例如“立即预约”“查看详情”"));
        clickProps.set("nth", MAPPER.createObjectNode().put("type", "integer")
                .put("description", "同名元素中的第几个，从 1 开始；不填默认 1"));
        clickProps.set("id", MAPPER.createObjectNode().put("type", "string")
                .put("description", "元素清单里的编号（可选，优先于 text）"));
        functions.add(fn("ui_click", "按文字或编号点击界面上的一个元素。", click));

        ObjectNode type = MAPPER.createObjectNode();
        type.put("type", "object");
        type.putArray("required").add("value");
        ObjectNode typeProps = type.putObject("properties");
        typeProps.set("value", MAPPER.createObjectNode().put("type", "string").put("description", "要填入的内容"));
        typeProps.set("text", MAPPER.createObjectNode().put("type", "string").put("description", "输入框的标签或占位文字"));
        typeProps.set("nth", MAPPER.createObjectNode().put("type", "integer").put("description", "同名输入框中的第几个，从 1 开始"));
        typeProps.set("id", MAPPER.createObjectNode().put("type", "string").put("description", "元素清单里的编号（可选）"));
        functions.add(fn("ui_type", "在输入框、文本域、下拉框（选择选项）、日期框或可编辑区域中填写/选择内容。", type));

        ObjectNode scroll = MAPPER.createObjectNode();
        scroll.put("type", "object");
        ObjectNode scrollProps = scroll.putObject("properties");
        scrollProps.set("direction", MAPPER.createObjectNode().put("type", "string")
                .put("description", "滚动方向：down 向下、up 向上、top 回到顶部、bottom 直达底部；不填默认 down"));
        scrollProps.set("text", MAPPER.createObjectNode().put("type", "string")
                .put("description", "可选：把文字包含该内容的元素滚动到屏幕中间"));
        functions.add(fn("ui_scroll", "上下滚动当前页面（或弹窗内容），查看屏幕外的内容。", scroll));

        functions.add(fn("ui_back", "返回上一个页面（撤回一次页面跳转）。", null));
        functions.add(fn("ui_close_dialog", "关闭当前打开的弹窗。", null));
        functions.add(fn("ui_undo", "撤回上一步界面操作：恢复路由、弹窗和输入内容。", null));

        ObjectNode speak = agent.putObject("speak").putObject("provider");
        speak.put("type", "deepgram").put("version", "v2").put("model", "flux-bo-zh").put("speed", 1.0);
        agent.put("greeting", GREETING);
        return root.toString();
    }

    private static ObjectNode fn(String name, String description, ObjectNode parameters) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("name", name);
        node.put("description", description);
        node.put("defer_until_eot", true);
        node.set("parameters", parameters == null ? MAPPER.createObjectNode().put("type", "object") : parameters);
        return node;
    }
}

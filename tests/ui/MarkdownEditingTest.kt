package ua.mentalruntime.ui.editor

fun main() {
    fun test(source: String, start: Int, end: Int, action: MarkdownAction, expected: String) {
        val result = applyMarkdown(source, start, end, action)
        check(result.text == expected) { "Expected $expected; got ${result.text}" }
        check(result.start in 0..result.text.length && result.end in result.start..result.text.length)
    }
    test("alpha beta gamma", 6, 10, MarkdownAction.BOLD, "alpha **beta** gamma")
    test("alpha beta gamma", 10, 6, MarkdownAction.ITALIC, "alpha _beta_ gamma")
    test("one\ntwo\nthree", 4, 7, MarkdownAction.H2, "one\n## two\nthree")
    test("one\ntwo\nthree", 0, 4, MarkdownAction.BULLET, "- one\ntwo\nthree")
    test("# one\n- two", 0, 11, MarkdownAction.NUMBERED, "1. one\n2. two")
    test("a\nb", 0, 3, MarkdownAction.CODE, "```\na\nb\n```")
    test("", 0, 0, MarkdownAction.H1, "# ")
    test("line", 4, 4, MarkdownAction.BOLD, "line****")
    check(applyMarkdown("line", 4, 4, MarkdownAction.BOLD).start == 6)
    println("OK: 8 Markdown formatting cases and caret placement")
}

package dev.ankanbera.berafall.engine.agent

/**
 * GBNF grammar constraining llama.cpp output so even 1.5B/3B models produce valid JSON actions.
 */
object GbnfActionGrammar {
    val actionJson: String = """
        root   ::= object
        object ::= "{" ws "\"action\"" ws ":" ws action-type ("," ws pair)* ws "}"
        action-type ::= "\"open_app\"" | "\"tap\"" | "\"type_text\"" | "\"scroll\"" | "\"highlight\"" | "\"confirm\"" | "\"handover\"" | "\"done\""
        pair   ::= string ws ":" ws value
        value  ::= string | number | boolean | "null"
        string ::= "\"" ([^"\\] | "\\" .)* "\""
        number ::= "-"? [0-9]+
        boolean ::= "true" | "false"
        ws     ::= [ \t\n]*
    """.trimIndent()
}

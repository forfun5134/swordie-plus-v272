// Signature-only stand-in for nashorn-core's script engine, and for the javax.script classes it implements.
//
// The real build takes nashorn-core from Maven; the sandbox has no such jar, and SkillInfo only hands formulas to
// ScriptEngine.eval, so for type checking an eval that returns a number is all the shape that is needed.
package org.openjdk.nashorn.api.scripting

import javax.script.ScriptEngine

class NashornScriptEngineFactory {
    fun getScriptEngine(name: String): ScriptEngine = throw UnsupportedOperationException("stub")
}

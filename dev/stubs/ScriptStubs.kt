// Signature-only stand-in for the javax.script API nashorn-core implements. The sandbox JDK no longer carries it
// either, so the shapes SkillInfo uses are declared here for type checking only.
package javax.script

interface ScriptEngine {
    fun eval(script: String): Any?

    fun eval(script: String, context: ScriptContext?): Any?
}

interface ScriptContext

open class ScriptException(message: String) : Exception(message)

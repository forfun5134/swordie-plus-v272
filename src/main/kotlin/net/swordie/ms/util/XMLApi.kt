package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import org.apache.logging.log4j.LogManager
import org.w3c.dom.Document
import org.w3c.dom.Node
import org.xml.sax.SAXException
import java.io.File
import java.io.IOException
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException

/**
 * Reads the WZ XML dumps: children of a node, attributes by name, and a node by its `name` attribute.
 *
 * The statics are `@JvmStatic` for the Java call sites; the instance constructor and [getRoot] (the node it was made
 * for) are kept because they were public in the original.
 */
class XMLApi(private val rootNode: Node) {

    fun getRoot(): Node = rootNode

    companion object {

        private val log = LogManager.getLogger()

        /** All children of [node], without the text nodes. */
        @JvmStatic
        fun getAllChildren(node: Node?): List<Node> {
            val result = ArrayList<Node>()
            if (node == null) {
                return result
            }
            var childNode = node.firstChild
            while (childNode != null) {
                if (!childNode.nodeName.contains("#text")) {
                    result.add(childNode)
                }
                childNode = childNode.nextSibling
            }
            return result
        }

        /** The attributes of [node] as a name to value map, or null when [node] is null. */
        @JvmStatic
        fun getAttributes(node: Node?): Map<String, String>? {
            if (node == null) {
                return null
            }
            val result = HashMap<String, String>()
            val namedNodeMap = node.attributes ?: return result
            for (i in 0 until namedNodeMap.length) {
                val n = namedNodeMap.item(i)
                result[n.nodeName] = n.nodeValue
            }
            return result
        }

        /** The parsed document of [file], or null when it cannot be parsed. */
        @JvmStatic
        fun getRoot(file: File): Document? {
            val dbFactory = DocumentBuilderFactory.newInstance()
            val dBuilder = try {
                dbFactory.newDocumentBuilder()
            } catch (e: ParserConfigurationException) {
                log.error("XMLApi.getRoot", e)
                return null
            }
            return try {
                dBuilder.parse(file)
            } catch (e: SAXException) {
                log.error("XMLApi.getRoot", e)
                null
            } catch (e: IOException) {
                log.error("XMLApi.getRoot", e)
                null
            }
        }

        /** Breadth first: the first child of [node] whose `name` attribute is [name], or null. */
        @JvmStatic
        fun getFirstChildByNameBF(node: Node?, name: String): Node? {
            val nodes = getAllChildren(node)
            for (n in nodes) {
                if (name == getAttributes(n)?.get("name")) {
                    return n
                }
            }
            for (n in nodes) {
                val child = getFirstChildByNameBF(n, name)
                if (child != null) {
                    return child
                }
            }
            return null
        }

        /** Depth first: the first child of [node] whose `name` attribute is [name], or null. */
        @JvmStatic
        fun getFirstChildByNameDF(node: Node?, name: String): Node? {
            for (n in getAllChildren(node)) {
                if (name == getAttributes(n)?.get("name")) {
                    return n
                }
                for (n2 in getAllChildren(n)) {
                    val child = getFirstChildByNameDF(n2, name)
                    if (child != null) {
                        return child
                    }
                }
            }
            return null
        }

        /** The first node called [nodeName] below the XML file at [xmlPath] (under the WZ dir), or null. */
        @JvmStatic
        fun getNodeByPath(xmlPath: String, nodeName: String): Node? {
            val file = File(ServerConstants.WZ_DIR + "/" + xmlPath + ".xml")
            val doc = getRoot(file) ?: return null
            val node = getAllChildren(doc).firstOrNull() ?: return null
            return getFirstChildByNameBF(node, nodeName)
        }

        @JvmStatic
        fun getNamedAttribute(node: Node?, name: String): String? = getAttributes(node)?.get(name)
    }
}

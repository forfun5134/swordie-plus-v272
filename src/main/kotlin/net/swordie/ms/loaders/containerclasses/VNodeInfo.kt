package net.swordie.ms.loaders.containerclasses

/**
 * @author Sjonnie
 * Created on 10/2/2018.
 */
class VNodeInfo {
    private var expEnforce: Int = 0
    private var extract: Int = 0
    private var nextExp: Int = 0

    fun getExpEnforce(): Int = expEnforce

    fun setExpEnforce(expEnforce: Int) {
        this.expEnforce = expEnforce
    }

    fun getExtract(): Int = extract

    fun setExtract(extract: Int) {
        this.extract = extract
    }

    fun getNextExp(): Int = nextExp

    fun setNextExp(nextExp: Int) {
        this.nextExp = nextExp
    }
}

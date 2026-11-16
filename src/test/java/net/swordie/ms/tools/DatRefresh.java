package net.swordie.ms.tools;

import net.swordie.ms.Server;

/** Brings the dat folder named by data.datDir up to the part versions the code reads (what a server start does). */
public class DatRefresh {
    public static void main(String[] args) {
        Server.updateDatParts();
        System.exit(0);
    }
}

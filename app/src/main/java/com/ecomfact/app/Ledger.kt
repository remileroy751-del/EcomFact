package com.ecomfact.app

internal data class Room(var name:String, var index:Int, var phone:String="", var debt:Int=0, var since:Long=0L)
internal data class Payment(var id:Long, var room:Int, var date:String, var amount:Int, var note:String="")
internal data class Bill(var id:Long, var room:Int, var roomName:String, var date:String, var oldIndex:Int, var newIndex:Int, var rate:Int, var unpaid:Int, var garbage:Int) {
    val consumption:Int get() = newIndex-oldIndex
    val energy:Int get() = consumption*rate
    val total:Int get() = energy+unpaid+garbage
    // Montant que cette facture ajoute au solde de la chambre (l'impayé reporté y est déjà).
    val charges:Int get() = energy+garbage
}

internal fun isLatestBill(bills:List<Bill>, x:Bill):Boolean = bills.none { it.room==x.room && it.id>x.id }

// Une facture antérieure à l'ajout de la chambre (chambre supprimée puis recréée) ne touche pas son solde.
private fun Room.owns(x:Bill) = x.id>=since

internal fun applyBillEdit(room:Room?, bills:List<Bill>, before:Bill, after:Bill) {
    if(room==null || !room.owns(after)) return
    room.debt += after.charges-before.charges
    if(isLatestBill(bills,after)) {
        room.debt += after.unpaid-before.unpaid
        if(room.index==before.newIndex) room.index=after.newIndex
    }
}

internal fun deleteBill(room:Room?, bills:MutableList<Bill>, x:Bill) {
    val latest=isLatestBill(bills,x)
    if(!bills.remove(x) || room==null || !room.owns(x)) return
    room.debt -= x.charges
    if(latest && room.index==x.newIndex) room.index=x.oldIndex
}

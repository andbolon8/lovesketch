package com.lovesketch.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.lovesketch.drawing.*
import com.lovesketch.ui.PairActivity

private const val TAG = "Sync"

class FirebaseSyncManager {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference
    var roomId: String? = null; private set
    val myUid: String? get() = auth.currentUser?.uid
    private var strokeListener: ChildEventListener? = null

    fun loadRoom(context: Context) {
        roomId = PairActivity.getRoomCode(context).ifEmpty { null }
        Log.d(TAG, "Room: ${roomId ?: "NONE"}")
    }

    fun auth(onDone: (() -> Unit)? = null) {
        if (auth.currentUser != null) { Log.d(TAG, "Authed: $myUid"); onDone?.invoke(); return }
        auth.signInAnonymously()
            .addOnSuccessListener { Log.d(TAG, "Auth OK: ${it.user?.uid}"); onDone?.invoke() }
            .addOnFailureListener { Log.e(TAG, "Auth FAIL: ${it.message}") }
    }

    fun sendStroke(stroke: Stroke) {
        val room = roomId ?: return; val uid = myUid ?: return
        val id = java.util.UUID.randomUUID().toString()
        val data = HashMap<String, Any>()
        data["id"] = id; data["senderId"] = uid; data["color"] = stroke.color
        data["width"] = stroke.width; data["timestamp"] = System.currentTimeMillis()
        data["points"] = stroke.points.map { mapOf("x" to it.x, "y" to it.y) }
        db.child("rooms").child(room).child("live_strokes").child(id).setValue(data)
            .addOnSuccessListener { Log.d(TAG, "✅ Stroke sent") }
            .addOnFailureListener { Log.e(TAG, "❌ Fail: ${it.message}") }
    }

    fun listenStrokes(onStroke: (Stroke) -> Unit) {
        val room = roomId ?: return
        Log.d(TAG, "👂 Listening: rooms/$room/live_strokes")
        strokeListener = object : ChildEventListener {
            override fun onChildAdded(snap: DataSnapshot, p: String?) {
                val s = parseStroke(snap) ?: return
                if (s.senderId != myUid) { Log.d(TAG, "📥 Partner stroke"); onStroke(s) }
            }
            override fun onChildChanged(s: DataSnapshot, p: String?) {}
            override fun onChildRemoved(s: DataSnapshot) {}
            override fun onChildMoved(s: DataSnapshot, p: String?) {}
            override fun onCancelled(e: DatabaseError) { Log.e(TAG, "Listen err: ${e.message}") }
        }
        db.child("rooms").child(room).child("live_strokes").addChildEventListener(strokeListener!!)
    }

    fun clearAllStrokes() {
        val room = roomId ?: return
        db.child("rooms").child(room).child("live_strokes").removeValue()
        db.child("rooms").child(room).child("push_drawings").removeValue()
        Log.d(TAG, "🗑 Cleared")
    }

    fun sendPushDrawing(strokes: List<Stroke>, onDone: (Boolean) -> Unit) {
        val room = roomId ?: run { onDone(false); return }
        val uid = myUid ?: run { onDone(false); return }
        val id = java.util.UUID.randomUUID().toString()
        val data = mapOf("id" to id, "senderId" to uid, "timestamp" to ServerValue.TIMESTAMP,
            "strokes" to strokes.map { s -> mapOf("color" to s.color, "width" to s.width,
                "points" to s.points.map { mapOf("x" to it.x, "y" to it.y) }) })
        db.child("rooms").child(room).child("push_drawings").child(id).setValue(data)
            .addOnSuccessListener { Log.d(TAG, "📨 Push sent"); onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun listenPushDrawings(onDrawing: (List<Stroke>) -> Unit) {
        val room = roomId ?: return
        db.child("rooms").child(room).child("push_drawings").addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snap: DataSnapshot, p: String?) {
                val sid = snap.child("senderId").getValue(String::class.java) ?: return
                if (sid == myUid) return
                val list = mutableListOf<Stroke>()
                for (ss in snap.child("strokes").children) {
                    val m = ss.value as? Map<*, *> ?: continue
                    val pts = (m["points"] as? List<*>)?.mapNotNull { pt ->
                        val pm = pt as? Map<*, *> ?: return@mapNotNull null
                        DrawPoint((pm["x"] as? Number)?.toFloat() ?: 0f, (pm["y"] as? Number)?.toFloat() ?: 0f)
                    } ?: continue
                    list.add(Stroke(points = pts, color = m["color"] as? String ?: "#FF6B8A",
                        width = (m["width"] as? Number)?.toFloat() ?: 8f, senderId = sid))
                }
                if (list.isNotEmpty()) { Log.d(TAG, "📨 Push received: ${list.size} strokes"); onDrawing(list) }
            }
            override fun onChildChanged(s: DataSnapshot, p: String?) {}
            override fun onChildRemoved(s: DataSnapshot) {}
            override fun onChildMoved(s: DataSnapshot, p: String?) {}
            override fun onCancelled(e: DatabaseError) {}
        })
    }

    fun stopListening() {
        val room = roomId ?: return
        strokeListener?.let { db.child("rooms").child(room).child("live_strokes").removeEventListener(it) }
        strokeListener = null
    }

    private fun parseStroke(snap: DataSnapshot): Stroke? {
        return try {
            val m = snap.value as? Map<*, *> ?: return null
            val pts = (m["points"] as? List<*>)?.mapNotNull { p ->
                val pm = p as? Map<*, *> ?: return@mapNotNull null
                DrawPoint((pm["x"] as? Number)?.toFloat() ?: 0f, (pm["y"] as? Number)?.toFloat() ?: 0f)
            } ?: emptyList()
            Stroke(id = m["id"] as? String ?: "", points = pts, color = m["color"] as? String ?: "#FF6B8A",
                width = (m["width"] as? Number)?.toFloat() ?: 8f, senderId = m["senderId"] as? String ?: "",
                timestamp = (m["timestamp"] as? Number)?.toLong() ?: 0L)
        } catch (e: Exception) { null }
    }
}

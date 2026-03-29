package com.lovesketch.wallpaper

import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.lovesketch.drawing.DrawPoint
import com.lovesketch.drawing.Stroke
import com.lovesketch.ui.PairActivity

private const val T = "WP"

class LoveSketchWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = WPEngine()

    inner class WPEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val strokes = mutableListOf<Stroke>()
        private val paint = Paint().apply { isAntiAlias = true; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        private var w = 1080f; private var h = 1920f; private var started = false; private var myUid: String? = null

        override fun onCreate(sh: SurfaceHolder) { super.onCreate(sh); tryStart() }
        override fun onSurfaceChanged(sh: SurfaceHolder, f: Int, width: Int, height: Int) { super.onSurfaceChanged(sh, f, width, height); w = width.toFloat(); h = height.toFloat(); drawFrame() }
        override fun onVisibilityChanged(v: Boolean) { if (v) { drawFrame(); tryStart() } }

        private fun tryStart() {
            if (started) return
            val room = PairActivity.getRoomCode(this@LoveSketchWallpaperService).ifEmpty { null } ?: return
            val auth = FirebaseAuth.getInstance()
            val go = { myUid = auth.currentUser?.uid; listen(room) }
            if (auth.currentUser != null) go() else auth.signInAnonymously().addOnSuccessListener { go() }
        }

        private fun listen(room: String) {
            if (started) return; started = true
            val db = FirebaseDatabase.getInstance().reference
            Log.d(T, "👂 room=$room uid=$myUid")

            db.child("rooms").child(room).child("live_strokes").addChildEventListener(object : ChildEventListener {
                override fun onChildAdded(s: DataSnapshot, p: String?) {
                    val st = parse(s); if (st != null && st.senderId != myUid) handler.post { strokes.add(st); drawFrame() }
                }
                override fun onChildChanged(s: DataSnapshot, p: String?) {}
                override fun onChildRemoved(s: DataSnapshot) {}
                override fun onChildMoved(s: DataSnapshot, p: String?) {}
                override fun onCancelled(e: DatabaseError) {}
            })

            db.child("rooms").child(room).child("push_drawings").addChildEventListener(object : ChildEventListener {
                override fun onChildAdded(s: DataSnapshot, p: String?) {
                    val sid = s.child("senderId").getValue(String::class.java) ?: return
                    if (sid == myUid) return
                    val list = mutableListOf<Stroke>()
                    for (ss in s.child("strokes").children) { val m = ss.value as? Map<*,*> ?: continue
                        val pts = (m["points"] as? List<*>)?.mapNotNull { pt -> val pm = pt as? Map<*,*> ?: return@mapNotNull null
                            DrawPoint((pm["x"] as? Number)?.toFloat() ?: 0f, (pm["y"] as? Number)?.toFloat() ?: 0f) } ?: continue
                        list.add(Stroke(points = pts, color = m["color"] as? String ?: "#FF6B8A", width = (m["width"] as? Number)?.toFloat() ?: 8f, senderId = sid)) }
                    if (list.isNotEmpty()) handler.post { strokes.clear(); strokes.addAll(list); drawFrame() }
                }
                override fun onChildChanged(s: DataSnapshot, p: String?) {}
                override fun onChildRemoved(s: DataSnapshot) {}
                override fun onChildMoved(s: DataSnapshot, p: String?) {}
                override fun onCancelled(e: DatabaseError) {}
            })

            // Очистка: когда live_strokes или push_drawings удалены
            db.child("rooms").child(room).child("live_strokes").addValueEventListener(object : ValueEventListener {
                var had = false
                override fun onDataChange(s: DataSnapshot) { val has = s.exists() && s.childrenCount > 0; if (had && !has) handler.post { strokes.clear(); drawFrame() }; had = has }
                override fun onCancelled(e: DatabaseError) {}
            })
            db.child("rooms").child(room).child("push_drawings").addValueEventListener(object : ValueEventListener {
                var had = false
                override fun onDataChange(s: DataSnapshot) { val has = s.exists() && s.childrenCount > 0; if (had && !has) handler.post { strokes.clear(); drawFrame() }; had = has }
                override fun onCancelled(e: DatabaseError) {}
            })
        }

        private fun drawFrame() {
            var c: Canvas? = null
            try { c = surfaceHolder.lockCanvas() ?: return; c.drawColor(Color.BLACK)
                if (strokes.isEmpty()) return
                val sc = w / 400f; val oy = (h - w) / 2f
                for (st in strokes) { if (st.points.size < 2) continue; val path = Path(); val pts = st.points
                    path.moveTo(pts[0].x*sc, pts[0].y*sc+oy)
                    for (i in 1 until pts.size) { val p=pts[i-1]; val q=pts[i]; path.quadTo(p.x*sc, p.y*sc+oy, (p.x+q.x)/2f*sc, (p.y+q.y)/2f*sc+oy) }
                    paint.color=st.colorInt(); paint.alpha=50; paint.strokeWidth=(st.width+8f)*sc; c.drawPath(path, paint)
                    paint.color=st.colorInt(); paint.alpha=255; paint.strokeWidth=st.width*sc; c.drawPath(path, paint) }
            } catch (_: Exception) {}
            finally { c?.let { try { surfaceHolder.unlockCanvasAndPost(it) } catch (_: Exception) {} } }
        }

        private fun parse(snap: DataSnapshot): Stroke? {
            return try { val m = snap.value as? Map<*,*> ?: return null
                val pts = (m["points"] as? List<*>)?.mapNotNull { p -> val pm = p as? Map<*,*> ?: return@mapNotNull null
                    DrawPoint((pm["x"] as? Number)?.toFloat() ?: 0f, (pm["y"] as? Number)?.toFloat() ?: 0f) } ?: emptyList()
                Stroke(id = m["id"] as? String ?: "", points = pts, color = m["color"] as? String ?: "#FF6B8A",
                    width = (m["width"] as? Number)?.toFloat() ?: 8f, senderId = m["senderId"] as? String ?: "",
                    timestamp = (m["timestamp"] as? Number)?.toLong() ?: 0L)
            } catch (_: Exception) { null }
        }
    }
}

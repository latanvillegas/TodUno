package com.example.domain

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Standard Euclidean geometry; not an exotic-sphere detector. */
internal object Geometry4D {
    data class Point(val x: Double, val y: Double, val z: Double, val w: Double) {
        fun squaredNorm() = x*x + y*y + z*z + w*w
    }
    data class Projected(val x: Double, val y: Double)
    data class Edge(val a: Int, val b: Int, val axis: Int)
    enum class Plane(val a: Int, val b: Int) { XY(0,1), XZ(0,2), XW(0,3), YZ(1,2), YW(1,3), ZW(2,3) }
    val vertices: List<Point> = List(16) { i ->
        fun sign(bit: Int) = if ((i and (1 shl bit)) == 0) -1.0 else 1.0
        Point(sign(0), sign(1), sign(2), sign(3))
    }
    val edges: List<Edge> = buildList {
        for (i in 0..15) for (axis in 0..3) {
            val j = i xor (1 shl axis)
            if (i < j) add(Edge(i, j, axis))
        }
    }
    fun rotate(p: Point, plane: Plane, radians: Double): Point {
        require(radians.isFinite())
        val v = doubleArrayOf(p.x,p.y,p.z,p.w)
        val a = v[plane.a]; val b = v[plane.b]
        val c = cos(radians); val s = sin(radians)
        v[plane.a] = a*c - b*s; v[plane.b] = a*s + b*c
        return Point(v[0],v[1],v[2],v[3])
    }
    fun project(p: Point): Projected {
        require(p.squaredNorm().isFinite() && p.squaredNorm() <= 4.0000001)
        val perspective = 4.0 / (4.0 - p.w)
        return Projected((p.x + 0.45*p.z)*perspective, (p.y - 0.30*p.z)*perspective)
    }
    /** Radius of the S³ section of the unit S⁴ at fifth coordinate v. */
    fun sphereSliceRadius(v: Double): Double {
        require(v.isFinite() && v in -1.0..1.0)
        return sqrt(1.0 - v*v)
    }
}

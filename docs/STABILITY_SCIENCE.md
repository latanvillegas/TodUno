# Stability: scientific accuracy

Base: 6f1a2716c2074111934aad0ab462bc8701952b71. Unreleased; no Android build or publication.

Calculator: explicit function-argument precedence, tiny nonzero values, scientific formatting, and removal of arbitrary near-zero/singularity snapping. Standard decimal display remains rounded; the calculator uses IEEE-754 double precision. Incomplete closing parentheses retain the existing preview behavior.

Astronomy: Espenak/Meeus piecewise Delta T model (without the optional ELP-specific adjustment), major phase instant in UT, global eclipse magnitude as diameter fraction, removal of unsupported local visibility estimates, and explicit date of maximum. Delta T approximates TT minus UT1; future values are predictions. No local horizon or Besselian path geometry is implemented. The supermoon criterion remains an approximate noon-distance heuristic. Existing eclipse and phase algorithms otherwise unchanged.

References:
- https://eclipse.gsfc.nasa.gov/LEcat5/deltatpoly.html
- https://aa.usno.navy.mil/calculated/moon/phases?year=2026
- https://aa.usno.navy.mil/calculated/moon/phases?date=2026-08-12&format=p&nump=50&submit=Get+Data
- https://eclipse.gsfc.nasa.gov/SEcat5/catkey.html

Five regression methods include five independently published phase instants, polynomial anchors, numeric edge cases and visibility claims. Ten minutes is a proposed acceptance threshold, not measured accuracy. All tests remain pending in Release CI. No claim of validated ephemeris accuracy or device behavior. Branch starts from main and requires integration review with other Stability slices. No main PR or dispatch until Release-only CI is resolved.

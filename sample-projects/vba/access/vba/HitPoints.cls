VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "HitPoints"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

' Hit points drop when the creature takes damage and recover when it rests in its lair.

Private mCurrent As Long
Private mMaximum As Long

Public Sub Init(ByVal maximum As Long)
    If maximum > MAX_HIT_POINTS Then maximum = MAX_HIT_POINTS
    mMaximum = maximum
    mCurrent = maximum
End Sub

Public Function Damage(ByVal amount As Long) As HitPoints
    mCurrent = mCurrent - amount
    If mCurrent < 0 Then mCurrent = 0
    Set Damage = Me
End Function

Public Function Rest() As HitPoints
    mCurrent = mMaximum
    Set Rest = Me
End Function

Public Property Get Current() As Long
    Current = mCurrent
End Property

Public Property Get Maximum() As Long
    Maximum = mMaximum
End Property

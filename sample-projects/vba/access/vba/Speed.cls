VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Speed"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private mKind As SpeedType
Private mFeetPerRound As Integer

Public Sub Init(ByVal kind As SpeedType, ByVal feetPerRound As Integer)
    mKind = kind
    mFeetPerRound = feetPerRound
End Sub

Public Property Get Kind() As SpeedType
    Kind = mKind
End Property

Public Property Get FeetPerRound() As Integer
    FeetPerRound = mFeetPerRound
End Property

Public Function WalkingFeet() As Integer
    Dim walkingSpeed As Integer
    If mKind = stWalking Then walkingSpeed = mFeetPerRound
    WalkingFeet = walkingSpeed
End Function

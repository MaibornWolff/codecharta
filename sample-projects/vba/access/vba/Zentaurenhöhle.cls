VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Zentaurenhöhle"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

' Die Zentaurenhöhle liegt unter dem Verlies. Rüstungsklasse und Trefferpunkte gehören zu jeder Kreatur.

Public rüstungsklasse As Integer
Private mBewohner As New Collection

Public Sub Beherberge(ByVal bewohner As Centaur)
    mBewohner.Add bewohner
End Sub

Public Function Beschreibe() As String
    Beschreibe = "Größe der Höhle: " & mBewohner.Count
End Function

VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "CreatureId"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private mValue As String

Public Property Get Value() As String
    Value = mValue
End Property

Public Sub Assign(ByVal text As String)
    mValue = text
End Sub

Public Sub Generate()
    mValue = Mid$(CreateObject("Scriptlet.TypeLib").GUID, 2, 36)
End Sub

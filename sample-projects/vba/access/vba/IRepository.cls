VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "IRepository"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

'@Interface

Public Sub Add(ByVal key As String, ByVal item As Variant)
End Sub

Public Function Fetch(ByVal key As String) As Variant
End Function

Public Function Exists(ByVal key As String) As Boolean
End Function

VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "EncounterEdgeCases"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

#If VBA7 Then
    Private Declare PtrSafe Function GetTickCount Lib "kernel32" () As Long
#Else
    Private Declare Function GetTickCount Lib "kernel32" () As Long
#End If

Public Event Roared(ByVal loudness As Long)

Private mGuardian As Creature
Private mDepth As Integer
Private mRoars As Long

Private Sub Class_Initialize()
    Set mGuardian = New Creature
End Sub

Private Sub Class_Terminate()
    Set mGuardian = Nothing
End Sub

Public Function DoLoopUntil(ByVal roll As Integer) As Integer
    Do
        roll = roll + RollD20()
    Loop Until roll > 20
    DoLoopUntil = roll
End Function

Public Function DoUntilLoop(ByVal roll As Integer) As Integer
    Do Until roll > 20
        roll = roll + 1
    Loop
    DoUntilLoop = roll
End Function

Public Function WhileWend(ByVal roll As Integer) As Integer
    While roll < 20
        roll = roll + 1
    Wend
    WhileWend = roll
End Function

Public Function DoLoopExitDo(ByVal roll As Integer) As Integer
    Do
        roll = roll + 1
        If roll > 20 Then Exit Do
    Loop
    DoLoopExitDo = roll
End Function

Public Function ForStepBack(ByVal count As Integer) As Integer
    Dim index As Integer
    For index = count To 1 Step -1
        If index = 13 Then Exit For
    Next index
    ForStepBack = index
End Function

Public Function SelectCaseRanges(ByVal roll As Integer) As String
    Select Case roll
        Case Is >= 20
            SelectCaseRanges = "critical"
        Case 10 To 19
            SelectCaseRanges = "hit"
        Case 1, 2, 3
            SelectCaseRanges = "fumble"
        Case Else
            SelectCaseRanges = "miss"
    End Select
End Function

Public Function ElseIfChain(ByVal roll As Integer) As String
    If roll >= 20 Then
        ElseIfChain = "critical"
    ElseIf roll >= 10 Then
        ElseIfChain = "hit"
    ElseIf roll > 1 Then
        ElseIfChain = "miss"
    Else
        ElseIfChain = "fumble"
    End If
End Function

Public Function SingleLineIfElse(ByVal roll As Integer) As Boolean
    If roll > 10 Then SingleLineIfElse = True Else SingleLineIfElse = False
End Function

Public Function NestedIIf(ByVal roll As Integer) As String
    NestedIIf = IIf(roll > 15, "hit", IIf(roll > 10, "graze", "miss"))
End Function

Public Function ChooseAndSwitch(ByVal roll As Integer) As String
    ChooseAndSwitch = Choose(roll, "one", "two") & Switch(roll > 10, "high", True, "low")
End Function

Public Function LogicalOperators(ByVal flying As Boolean, ByVal swimming As Boolean) As Boolean
    LogicalOperators = (flying Xor swimming) Or (flying Eqv swimming) And (flying Imp swimming)
End Function

Public Function NotAndOr(ByVal flying As Boolean, ByVal swimming As Boolean, ByVal climbing As Boolean) As Boolean
    If flying And Not swimming Or climbing Then NotAndOr = True
End Function

Public Function BitwiseAnd(ByVal flags As Long) As Boolean
    BitwiseAnd = (flags And 4) = 4
End Function

Public Function LikeOperator(ByVal name As String) As Boolean
    LikeOperator = Not name Like "C*"
End Function

Public Function TypeOfIs(ByVal target As Object) As Boolean
    If TypeOf target Is Centaur Then TypeOfIs = True
End Function

Public Sub DebugAssert(ByVal roll As Integer)
    Debug.Assert roll > 0 And roll < 21
End Sub

Public Function OnErrorResumeNext() As Long
    On Error Resume Next
    OnErrorResumeNext = 1 / mRoars
    On Error GoTo 0
End Function

Public Function ResumeNextHandler() As Long
    On Error GoTo Handler
    ResumeNextHandler = 1 / mRoars
    Exit Function
Handler:
    Resume Next
End Function

Public Function LineNumbers() As Long
10  On Error GoTo 30
20  LineNumbers = 1 / mRoars
30  LineNumbers = Erl
End Function

Public Function GoSubReturn(ByVal roll As Integer) As Integer
    GoSub AddBonus
    GoSubReturn = roll
    Exit Function
AddBonus:
    roll = roll + 2
    Return
End Function

Public Function GoToLabel(ByVal roll As Integer) As String
    If roll = 1 Then GoTo Miss
    GoToLabel = "hit"
    Exit Function
Miss:
    GoToLabel = "miss"
End Function

Public Function OnGoTo(ByVal choice As Integer) As String
    On choice GoTo Charge, Retreat
    Exit Function
Charge:
    OnGoTo = "charge"
    Exit Function
Retreat:
    OnGoTo = "retreat"
End Function

Public Sub WithBlock(ByVal target As Creature)
    With target.Health
        .Damage 1
        .Rest
    End With
End Sub

Public Function OptionalParameters(ByVal roll As Integer, Optional ByVal bonus As Integer = 2, Optional ByRef critical As Boolean) As Integer
    critical = (roll = 20)
    OptionalParameters = roll + bonus
End Function

Public Function ParamArrayRolls(ParamArray rolls() As Variant) As Long
    Dim oneRoll As Variant
    For Each oneRoll In rolls
        ParamArrayRolls = ParamArrayRolls + oneRoll
    Next oneRoll
End Function

Public Function StaticLocal() As Long
    Static calls As Long
    calls = calls + 1
    StaticLocal = calls
End Function

Public Static Function StaticProcedure() As Long
    Dim calls As Long
    calls = calls + 1
    StaticProcedure = calls
End Function

Public Property Get Guardian() As Creature
    Set Guardian = mGuardian
End Property

Public Property Set Guardian(ByVal value As Creature)
    Set mGuardian = value
End Property

Public Property Get Depth() As Integer
    Depth = mDepth
End Property

Public Property Let Depth(ByVal value As Integer)
    mDepth = value
End Property

Friend Function FriendRoll() As Integer
    FriendRoll = RollD20()
End Function

Public Sub Roar()
    mRoars = mRoars + 1
    RaiseEvent Roared(mRoars)
End Sub

#If DEBUG_ROLLS Then
Private Function TraceLevel() As Integer
    TraceLevel = 2
End Function
#Else
Private Function TraceLevel() As Integer
    TraceLevel = 0
End Function
#End If

Public Function StringsWithCommentMarkers() As String
    StringsWithCommentMarkers = "cellar'dungeon" & "Rem not a comment" & """lair ' hoard"""
End Function

Public Sub RemComments()
    Rem an old comment that roars in the cellar
    mRoars = 0: Rem a comment after a colon
End Sub

Public Function LineContinuation(ByVal roll As Integer, ByVal bonus As Integer) As Integer
    LineContinuation = roll + _
        bonus + _
        RollD20()
End Function

Public Function MultipleStatements(ByVal roll As Integer) As Integer
    Dim low As Integer: Dim high As Integer: low = 1: high = 20
    If roll < low Then roll = low: If roll > high Then roll = high
    MultipleStatements = roll
End Function

Public Function TypeSuffixes() As String
    Dim count%, label$
    count% = 3
    label$ = Mid$("centaur", 1, count%)
    TypeSuffixes = label$
End Function

Public Function DateLiteral() As Date
    DateLiteral = #12/4/2026#
End Function

Public Sub ReDimPreserve()
    Dim rolls() As Integer
    ReDim rolls(1 To 2)
    ReDim Preserve rolls(1 To 4)
    Erase rolls
End Sub

Public Function RoutinesByName(ByVal target As Object) As Variant
    CallByName target, "Roar", VbMethod
    RoutinesByName = Application.Run("modDice.RollD20") + Eval("RollD20() * 2")
End Function

Public Function FourCallChain(ByVal subject As Creature) As Long
    FourCallChain = subject.Health().Damage(1).Rest().Current()
End Function

Public Function ElapsedTicks() As Long
    ElapsedTicks = GetTickCount()
End Function

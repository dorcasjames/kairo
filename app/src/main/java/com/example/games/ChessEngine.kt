package com.example.games

import kotlin.math.abs

enum class PieceColor { WHITE, BLACK }

enum class PieceType(val materialValue: Int) {
    PAWN(100),
    KNIGHT(320),
    BISHOP(330),
    ROOK(500),
    QUEEN(900),
    KING(20000)
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
) {
    fun symbol(): String = when (color) {
        PieceColor.WHITE -> when (type) {
            PieceType.KING -> "♔"
            PieceType.QUEEN -> "♕"
            PieceType.ROOK -> "♖"
            PieceType.BISHOP -> "♗"
            PieceType.KNIGHT -> "♘"
            PieceType.PAWN -> "♙"
        }
        PieceColor.BLACK -> when (type) {
            PieceType.KING -> "♚"
            PieceType.QUEEN -> "♛"
            PieceType.ROOK -> "♜"
            PieceType.BISHOP -> "♝"
            PieceType.KNIGHT -> "♞"
            PieceType.PAWN -> "♟"
        }
    }
}

data class ChessPos(val row: Int, val col: Int) {
    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = 8 - row
        return "$file$rank"
    }

    companion object {
        fun fromAlgebraic(token: String): ChessPos? {
            val clean = token.trim().lowercase()
            if (clean.length != 2) return null
            val col = clean[0] - 'a'
            val rank = clean[1] - '0'
            val row = 8 - rank
            if (row !in 0..7 || col !in 0..7) return null
            return ChessPos(row, col)
        }
    }
}

data class ChessMove(
    val from: ChessPos,
    val to: ChessPos
)

data class ChessGameState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val lastMoveText: String = "White to move. Tap a piece or enter move like e2 e4.",
    val isCheck: Boolean = false,
    val gameOverMessage: String? = null,
    val whiteScore: Int = 0,
    val blackScore: Int = 0
)

object ChessEngine {

    fun initialState(): ChessGameState {
        val board = MutableList(8) { MutableList<ChessPiece?>(8) { null } }
        val backRank = listOf(
            PieceType.ROOK,
            PieceType.KNIGHT,
            PieceType.BISHOP,
            PieceType.QUEEN,
            PieceType.KING,
            PieceType.BISHOP,
            PieceType.KNIGHT,
            PieceType.ROOK
        )
        for (c in 0..7) {
            board[0][c] = ChessPiece(backRank[c], PieceColor.BLACK)
            board[1][c] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            board[6][c] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
            board[7][c] = ChessPiece(backRank[c], PieceColor.WHITE)
        }
        return ChessGameState(board = board.map { it.toList() })
    }

    fun legalMovesFrom(board: List<List<ChessPiece?>>, from: ChessPos): List<ChessPos> {
        val piece = board[from.row][from.col] ?: return emptyList()
        return pseudoLegalMoves(board, from, piece).filter { dest ->
            val nextBoard = applyMoveRaw(board, ChessMove(from, dest))
            !isKingInCheck(nextBoard, piece.color)
        }
    }

    fun allLegalMovesForColor(board: List<List<ChessPiece?>>, color: PieceColor): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color) {
                    val from = ChessPos(r, c)
                    for (dest in legalMovesFrom(board, from)) {
                        moves.add(ChessMove(from, dest))
                    }
                }
            }
        }
        return moves
    }

    fun makeMove(state: ChessGameState, move: ChessMove): ChessGameState {
        if (state.gameOverMessage != null) return state
        val moving = state.board[move.from.row][move.from.col] ?: return state
        if (moving.color != state.turn) return state
        val legal = legalMovesFrom(state.board, move.from)
        if (move.to !in legal) return state

        val captured = state.board[move.to.row][move.to.col]
        val nextBoard = applyMoveRaw(state.board, move)
        val nextTurn = if (state.turn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        val opponentInCheck = isKingInCheck(nextBoard, nextTurn)
        val opponentMoves = allLegalMovesForColor(nextBoard, nextTurn)

        val capturePoints = (captured?.type?.materialValue ?: 0) / 100
        val newWhiteScore = state.whiteScore + if (state.turn == PieceColor.WHITE) capturePoints else 0
        val newBlackScore = state.blackScore + if (state.turn == PieceColor.BLACK) capturePoints else 0

        val gameOver = when {
            opponentMoves.isEmpty() && opponentInCheck -> {
                val winner = if (state.turn == PieceColor.WHITE) "You" else "Kairo"
                "Checkmate! $winner won the game."
            }
            opponentMoves.isEmpty() -> "Stalemate! The match ended in a draw."
            else -> null
        }

        val actor = if (moving.color == PieceColor.WHITE) "You" else "Kairo"
        val checkSuffix = if (opponentInCheck && gameOver == null) " Check!" else ""
        val captureSuffix = if (captured != null) " (captured ${captured.type.name.lowercase()})" else ""
        val moveDesc = "$actor played ${moving.type.name.lowercase()} ${move.from.toAlgebraic()} to ${move.to.toAlgebraic()}$captureSuffix.$checkSuffix"

        return state.copy(
            board = nextBoard,
            turn = nextTurn,
            lastMoveText = gameOver ?: moveDesc,
            isCheck = opponentInCheck,
            gameOverMessage = gameOver,
            whiteScore = newWhiteScore,
            blackScore = newBlackScore
        )
    }

    fun pickBestMoveForBlack(state: ChessGameState): ChessMove? {
        val legalMoves = allLegalMovesForColor(state.board, PieceColor.BLACK)
        if (legalMoves.isEmpty()) return null

        var bestMove = legalMoves.first()
        var bestScore = Int.MIN_VALUE

        for (move in legalMoves) {
            val nextBoard = applyMoveRaw(state.board, move)
            var score = evaluateBoardForBlack(nextBoard)
            if (isKingInCheck(nextBoard, PieceColor.WHITE)) {
                score += 45
            }
            // Small positional tie-breaker for center squares
            val centerBonus = (3 - abs(3.5 - move.to.row)).toInt() + (3 - abs(3.5 - move.to.col)).toInt()
            score += centerBonus * 4
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return bestMove
    }

    private fun evaluateBoardForBlack(board: List<List<ChessPiece?>>): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                val value = p.type.materialValue
                score += if (p.color == PieceColor.BLACK) value else -value
            }
        }
        return score
    }

    private fun applyMoveRaw(board: List<List<ChessPiece?>>, move: ChessMove): List<List<ChessPiece?>> {
        val mutable = board.map { it.toMutableList() }
        val moving = mutable[move.from.row][move.from.col] ?: return board
        mutable[move.from.row][move.from.col] = null
        val promoted = if (moving.type == PieceType.PAWN && (move.to.row == 0 || move.to.row == 7)) {
            moving.copy(type = PieceType.QUEEN)
        } else {
            moving
        }
        mutable[move.to.row][move.to.col] = promoted
        return mutable.map { it.toList() }
    }

    private fun isKingInCheck(board: List<List<ChessPiece?>>, kingColor: PieceColor): Boolean {
        var kingPos: ChessPos? = null
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == kingColor && p.type == PieceType.KING) {
                    kingPos = ChessPos(r, c)
                    break
                }
            }
        }
        val target = kingPos ?: return true
        val attackerColor = if (kingColor == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == attackerColor) {
                    if (target in pseudoLegalMoves(board, ChessPos(r, c), p)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun pseudoLegalMoves(
        board: List<List<ChessPiece?>>,
        from: ChessPos,
        piece: ChessPiece
    ): List<ChessPos> {
        val moves = mutableListOf<ChessPos>()
        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
                val oneStep = from.row + dir
                if (oneStep in 0..7 && board[oneStep][from.col] == null) {
                    moves.add(ChessPos(oneStep, from.col))
                    val twoStep = from.row + dir * 2
                    if (from.row == startRow && twoStep in 0..7 && board[twoStep][from.col] == null) {
                        moves.add(ChessPos(twoStep, from.col))
                    }
                }
                for (dc in listOf(-1, 1)) {
                    val nr = from.row + dir
                    val nc = from.col + dc
                    if (nr in 0..7 && nc in 0..7) {
                        val target = board[nr][nc]
                        if (target != null && target.color != piece.color) {
                            moves.add(ChessPos(nr, nc))
                        }
                    }
                }
            }
            PieceType.KNIGHT -> {
                val offsets = listOf(
                    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                    1 to -2, 1 to 2, 2 to -1, 2 to 1
                )
                for ((dr, dc) in offsets) {
                    val nr = from.row + dr
                    val nc = from.col + dc
                    if (nr in 0..7 && nc in 0..7) {
                        val target = board[nr][nc]
                        if (target == null || target.color != piece.color) {
                            moves.add(ChessPos(nr, nc))
                        }
                    }
                }
            }
            PieceType.BISHOP -> addSlidingMoves(board, from, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            PieceType.ROOK -> addSlidingMoves(board, from, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            PieceType.QUEEN -> addSlidingMoves(
                board,
                from,
                piece.color,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )
            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = from.row + dr
                        val nc = from.col + dc
                        if (nr in 0..7 && nc in 0..7) {
                            val target = board[nr][nc]
                            if (target == null || target.color != piece.color) {
                                moves.add(ChessPos(nr, nc))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        board: List<List<ChessPiece?>>,
        from: ChessPos,
        color: PieceColor,
        directions: List<Pair<Int, Int>>,
        out: MutableList<ChessPos>
    ) {
        for ((dr, dc) in directions) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val target = board[r][c]
                if (target == null) {
                    out.add(ChessPos(r, c))
                } else {
                    if (target.color != color) {
                        out.add(ChessPos(r, c))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }
}
